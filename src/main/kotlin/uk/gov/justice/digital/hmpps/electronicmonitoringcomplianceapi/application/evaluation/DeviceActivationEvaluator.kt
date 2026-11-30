package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.evaluation

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import java.time.Instant

interface DeviceActivationEvaluator {
  fun evaluate(
    activationId: DeviceActivationId,
    evaluatedAt: Instant,
  )
}
