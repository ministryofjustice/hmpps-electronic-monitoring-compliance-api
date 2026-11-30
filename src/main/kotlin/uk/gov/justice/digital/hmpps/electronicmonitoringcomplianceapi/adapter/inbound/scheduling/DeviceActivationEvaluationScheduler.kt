package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.inbound.scheduling

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.evaluation.ProcessDueDeviceEvaluations

@Component
class DeviceActivationEvaluationScheduler(
  private val processDueDeviceEvaluations: ProcessDueDeviceEvaluations,
) {
  @Scheduled(
    fixedDelayString = "\${compliance.evaluation.fixed-delay:PT1S}",
    initialDelayString = "\${compliance.evaluation.initial-delay:PT30S}",
  )
  fun evaluate() {
    processDueDeviceEvaluations.execute()
  }
}
