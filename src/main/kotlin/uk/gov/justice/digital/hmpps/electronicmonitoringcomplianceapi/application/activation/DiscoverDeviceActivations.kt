package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.activation

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation.DeviceActivationEvaluationSchedule
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.ElectronicMonitoringDataStore
import java.time.Clock

@Service
class DiscoverDeviceActivations(
  private val source: ElectronicMonitoringDataStore,
  private val store: DeviceActivationStore,
  private val evaluationScheduler: DeviceActivationEvaluationSchedule,
  private val clock: Clock,
) {
  fun execute() {
    var count = 0

    source.getDeviceActivations().forEach { activation ->
      store.upsert(activation)

      if (activation.deactivationDate == null) {
        evaluationScheduler.register(
          activation.id,
          clock.instant(),
        )
      } else {
        evaluationScheduler.cancel(activation.id)
      }

      count++
    }

    log.info("Processed {} device activations", count)
  }

  private companion object {
    private val log =
      LoggerFactory.getLogger(DiscoverDeviceActivations::class.java)
  }
}
