package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.activation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivation
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeDeviceActivationEvaluationSchedule
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeDeviceActivationStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils.FakeElectronicMonitoringDataStore
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class DiscoverDeviceActivationsTest {

  private val clock = Clock.fixed(
    Instant.parse("2026-09-22T10:00:00Z"),
    ZoneOffset.UTC,
  )

  @Test
  fun `it registers new activations`() {
    // Given a new activation
    val activation = createActivation()

    // And the activation exists in the upstream store
    val dataStore = FakeElectronicMonitoringDataStore(deviceActivations = listOf(activation))
    val store = FakeDeviceActivationStore()
    val evaluationStore = FakeDeviceActivationEvaluationSchedule()
    val useCase = DiscoverDeviceActivations(dataStore, store, evaluationStore, clock)

    // When the use case is executed
    useCase.execute()

    // Then the activation is registered in the local store
    assertThat(store.activations).containsExactly(activation)
  }

  @Test
  fun `registers an active activation for evaluation`() {
    val activation = createActivation()
    val source = FakeElectronicMonitoringDataStore(
      deviceActivations = listOf(activation),
    )
    val store = FakeDeviceActivationStore()
    val schedule = FakeDeviceActivationEvaluationSchedule(clock.instant())

    DiscoverDeviceActivations(source, store, schedule, clock).execute()

    assertThat(schedule.registered[activation.id])
      .isEqualTo(clock.instant())
  }

  @Test
  fun `does not schedule a historical deactivated activation`() {
    val activation = createActivation(
      deactivationDate = Instant.parse("2026-09-21T10:00:00Z"),
    )
    val source = FakeElectronicMonitoringDataStore(
      deviceActivations = listOf(activation),
    )
    val store = FakeDeviceActivationStore()
    val schedule = FakeDeviceActivationEvaluationSchedule(clock.instant())

    DiscoverDeviceActivations(source, store, schedule, clock).execute()

    assertThat(schedule.registered)
      .doesNotContainKey(activation.id)
  }

  @Test
  fun `cancels evaluation when an activation is deactivated`() {
    val activation = createActivation(
      deactivationDate = Instant.parse("2026-09-23T10:00:00Z"),
    )
    val source = FakeElectronicMonitoringDataStore(
      deviceActivations = listOf(activation),
    )
    val store = FakeDeviceActivationStore()
    val schedule = FakeDeviceActivationEvaluationSchedule(clock.instant())

    schedule.register(activation.id, clock.instant())

    DiscoverDeviceActivations(source, store, schedule, clock).execute()

    assertThat(schedule.registered)
      .doesNotContainKey(activation.id)
  }

  @Test
  fun `repeated discovery does not reset evaluation progress`() {
    val activation = createActivation()
    val source = FakeElectronicMonitoringDataStore(
      deviceActivations = listOf(activation),
    )
    val store = FakeDeviceActivationStore()
    val schedule = FakeDeviceActivationEvaluationSchedule(clock.instant())

    val useCase = DiscoverDeviceActivations(
      source,
      store,
      schedule,
      clock,
    )

    useCase.execute()

    val claim = schedule.claimDue(
      1,
      clock.instant().plusSeconds(120),
    ).single()

    schedule.complete(claim, clock.instant().plusSeconds(60))

    useCase.execute()

    assertThat(schedule.registered[activation.id])
      .isEqualTo(clock.instant().plusSeconds(60))
  }

  private fun createActivation(
    id: Long = 1L,
    deviceId: Long = 123,
    activationDate: Instant =
      Instant.parse("2026-01-01T10:00:00Z"),
    deactivationDate: Instant? = null,
  ) = DeviceActivation(
    id = DeviceActivationId(id),
    deviceId = DeviceId(deviceId),
    activationDate = activationDate,
    deactivationDate = deactivationDate,
  )
}
