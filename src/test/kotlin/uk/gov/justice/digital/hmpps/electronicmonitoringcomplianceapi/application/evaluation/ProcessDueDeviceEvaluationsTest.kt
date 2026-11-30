package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.evaluation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeDeviceActivationEvaluationSchedule
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ProcessDueDeviceEvaluationsTest {

  private val now = Instant.parse("2026-09-22T10:00:00Z")
  private val clock = Clock.fixed(now, ZoneOffset.UTC)

  private val schedule =
    FakeDeviceActivationEvaluationSchedule(now)

  private val evaluator = RecordingEvaluator()

  private val useCase = ProcessDueDeviceEvaluations(
    schedule,
    evaluator,
    clock,
  )

  @Test
  fun `evaluates due activations`() {
    schedule.register(DeviceActivationId(1L), now)
    schedule.register(DeviceActivationId(2L), now)

    useCase.execute()

    assertThat(evaluator.evaluations).containsExactly(
      DeviceActivationId(1L) to now,
      DeviceActivationId(2L) to now,
    )
  }

  @Test
  fun `does not evaluate activations that are not due`() {
    schedule.register(
      DeviceActivationId(1L),
      now.plusSeconds(60),
    )

    useCase.execute()

    assertThat(evaluator.evaluations).isEmpty()
  }

  @Test
  fun `advances evaluation by one minute on success`() {
    val id = DeviceActivationId(1L)
    schedule.register(id, now)

    useCase.execute()

    assertThat(schedule.registered[id])
      .isEqualTo(now.plusSeconds(60))
  }

  @Test
  fun `does not immediately evaluate completed work again`() {
    val id = DeviceActivationId(1L)
    schedule.register(id, now)

    useCase.execute()
    useCase.execute()

    assertThat(evaluator.evaluations).hasSize(1)
  }

  @Test
  fun `preserves scheduled time when evaluation fails`() {
    val id = DeviceActivationId(1L)
    schedule.register(id, now)
    evaluator.failFor = id

    useCase.execute()

    assertThat(schedule.registered[id]).isEqualTo(now)
  }

  @Test
  fun `continues processing after an evaluation fails`() {
    val first = DeviceActivationId(1L)
    val second = DeviceActivationId(2L)

    schedule.register(first, now)
    schedule.register(second, now)
    evaluator.failFor = first

    useCase.execute()

    assertThat(evaluator.evaluations).containsExactly(
      first to now,
      second to now,
    )

    assertThat(schedule.registered[first]).isEqualTo(now)
    assertThat(schedule.registered[second])
      .isEqualTo(now.plusSeconds(60))
  }

  @Test
  fun `processes at most 100 activations per invocation`() {
    (1L..150L).forEach {
      schedule.register(DeviceActivationId(it), now)
    }

    useCase.execute()

    assertThat(evaluator.evaluations).hasSize(100)
  }

  private class RecordingEvaluator : DeviceActivationEvaluator {
    val evaluations =
      mutableListOf<Pair<DeviceActivationId, Instant>>()

    var failFor: DeviceActivationId? = null

    override fun evaluate(
      activationId: DeviceActivationId,
      evaluatedAt: Instant,
    ) {
      evaluations.add(activationId to evaluatedAt)

      if (activationId == failFor) {
        throw IllegalStateException("Evaluation failed")
      }
    }
  }
}
