
package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.integration.adapter.outbound.persistence.evaluation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation.DeviceActivationEvaluationSchedule
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.integration.IntegrationTestBase
import java.sql.Timestamp
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class DeviceActivationEvaluationAdapterTest : IntegrationTestBase() {

  @Autowired
  private lateinit var schedule: DeviceActivationEvaluationSchedule

  @Autowired
  private lateinit var jdbcTemplate: JdbcTemplate

  private val due = Instant.parse("2026-01-01T10:00:00Z")

  private fun leaseUntil(): Instant = Instant.now().plusSeconds(120)

  @BeforeEach
  fun setUp() {
    jdbcTemplate.update(
      "DELETE FROM device_activation_evaluation_schedule",
    )
    jdbcTemplate.update(
      "DELETE FROM device_activation",
    )
  }

  @Test
  fun `registers an activation for evaluation`() {
    val id = createActivation(1L)

    schedule.register(id, due)

    assertThat(scheduledAt(id)).isEqualTo(due)
  }

  @Test
  fun `registration is idempotent and preserves progress`() {
    val id = createActivation(1L)

    schedule.register(id, due)
    schedule.register(id, due.plusSeconds(300))

    assertThat(scheduledAt(id)).isEqualTo(due)
    assertThat(scheduleCount()).isEqualTo(1)
  }

  @Test
  fun `claims due activations`() {
    val first = createActivation(1L)
    val second = createActivation(2L)

    schedule.register(first, due)
    schedule.register(second, due)

    val claims = schedule.claimDue(10, leaseUntil())

    assertThat(claims.map { it.activationId })
      .containsExactly(first, second)

    assertThat(claims.map { it.evaluatedAt })
      .containsOnly(due)
  }

  @Test
  fun `does not claim future evaluations`() {
    val id = createActivation(1L)

    schedule.register(id, Instant.now().plusSeconds(3600))

    assertThat(schedule.claimDue(10, leaseUntil()))
      .isEmpty()
  }

  @Test
  fun `does not claim an activation with an active lease`() {
    val id = createActivation(1L)
    schedule.register(id, due)

    val first = schedule.claimDue(1, leaseUntil())

    assertThat(first).hasSize(1)
    assertThat(schedule.claimDue(1, leaseUntil()))
      .isEmpty()
  }

  @Test
  fun `completing a claim advances its evaluation time`() {
    val id = createActivation(1L)
    schedule.register(id, due)

    val claim = schedule.claimDue(1, leaseUntil()).single()
    val next = due.plusSeconds(60)

    assertThat(schedule.complete(claim, next)).isTrue()
    assertThat(scheduledAt(id)).isEqualTo(next)

    assertThat(schedule.claimDue(1, leaseUntil()))
      .hasSize(1)
  }

  @Test
  fun `releasing a claim preserves its scheduled time`() {
    val id = createActivation(1L)
    schedule.register(id, due)

    val claim = schedule.claimDue(1, leaseUntil()).single()

    assertThat(schedule.release(claim)).isTrue()
    assertThat(scheduledAt(id)).isEqualTo(due)

    val retry = schedule.claimDue(1, leaseUntil()).single()

    assertThat(retry.evaluatedAt).isEqualTo(due)
  }

  @Test
  fun `an expired claim can be reclaimed`() {
    val id = createActivation(1L)
    schedule.register(id, due)

    val original = schedule.claimDue(
      1,
      Instant.now().plusSeconds(120),
    ).single()

    jdbcTemplate.update(
      """
        UPDATE device_activation_evaluation_schedule
        SET claimed_until = now() - interval '1 second'
        WHERE device_activation_id = ?
      """.trimIndent(),
      id.value,
    )

    val replacement = schedule.claimDue(1, leaseUntil()).single()

    assertThat(replacement.activationId).isEqualTo(id)
    assertThat(replacement.claimToken)
      .isNotEqualTo(original.claimToken)
  }

  @Test
  fun `stale claims cannot complete or release work`() {
    val id = createActivation(1L)
    schedule.register(id, due)

    val original = schedule.claimDue(1, leaseUntil()).single()

    jdbcTemplate.update(
      """
        UPDATE device_activation_evaluation_schedule
        SET claimed_until = now() - interval '1 second'
        WHERE device_activation_id = ?
      """.trimIndent(),
      id.value,
    )

    val replacement = schedule.claimDue(1, leaseUntil()).single()

    assertThat(
      schedule.complete(original, due.plusSeconds(60)),
    ).isFalse()

    assertThat(schedule.release(original)).isFalse()

    assertThat(
      schedule.complete(replacement, due.plusSeconds(60)),
    ).isTrue()
  }

  @Test
  fun `cancelling an activation removes scheduled work`() {
    val id = createActivation(1L)
    schedule.register(id, due)

    schedule.cancel(id)

    assertThat(scheduleCount()).isZero()
    assertThat(schedule.claimDue(10, leaseUntil()))
      .isEmpty()
  }

  @Test
  fun `cancelling a claimed activation prevents completion`() {
    val id = createActivation(1L)
    schedule.register(id, due)

    val claim = schedule.claimDue(1, leaseUntil()).single()

    schedule.cancel(id)

    assertThat(
      schedule.complete(claim, due.plusSeconds(60)),
    ).isFalse()
    assertThat(schedule.release(claim)).isFalse()
  }

  @Test
  fun `cancelling an unknown activation is harmless`() {
    schedule.cancel(DeviceActivationId(999999L))

    assertThat(scheduleCount()).isZero()
  }

  @Test
  fun `concurrent workers claim different activations`() {
    (1L..20L).forEach { id ->
      schedule.register(createActivation(id), due)
    }

    val start = CountDownLatch(1)
    val executor = Executors.newFixedThreadPool(2)

    try {
      val tasks = (1..2).map {
        executor.submit<List<Long>> {
          check(start.await(5, TimeUnit.SECONDS))

          schedule.claimDue(10, leaseUntil())
            .map { it.activationId.value }
        }
      }

      start.countDown()

      val first = tasks[0].get(10, TimeUnit.SECONDS)
      val second = tasks[1].get(10, TimeUnit.SECONDS)

      assertThat(first).hasSize(10)
      assertThat(second).hasSize(10)
      assertThat(first.intersect(second.toSet())).isEmpty()
      assertThat((first + second).toSet()).hasSize(20)
    } finally {
      executor.shutdownNow()
    }
  }

  private fun createActivation(id: Long): DeviceActivationId {
    jdbcTemplate.update(
      """
        INSERT INTO device_activation (
          id,
          device_id,
          activation_date,
          deactivation_date
        )
        VALUES (?, ?, ?, NULL)
      """.trimIndent(),
      id,
      id + 1000,
      Timestamp.from(due),
    )

    return DeviceActivationId(id)
  }

  private fun scheduledAt(id: DeviceActivationId): Instant = jdbcTemplate.queryForObject(
    """
        SELECT next_evaluation_at
        FROM device_activation_evaluation_schedule
        WHERE device_activation_id = ?
    """.trimIndent(),
    Timestamp::class.java,
    id.value,
  )!!.toInstant()

  private fun scheduleCount(): Long = jdbcTemplate.queryForObject(
    "SELECT COUNT(*) FROM device_activation_evaluation_schedule",
    Long::class.java,
  )!!
}
