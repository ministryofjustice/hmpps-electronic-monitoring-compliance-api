package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.evaluation

import org.springframework.stereotype.Component

@Component
class TempDeviceActivationEvaluator : DeviceActivationEvaluator {
  override fun evaluate(
    activationId: uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId,
    evaluatedAt: java.time.Instant,
  ) {
    // No-op
  }
}
