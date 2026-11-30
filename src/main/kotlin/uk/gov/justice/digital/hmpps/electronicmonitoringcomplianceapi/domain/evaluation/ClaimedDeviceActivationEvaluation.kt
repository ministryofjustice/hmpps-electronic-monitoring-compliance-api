package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import java.time.Instant
import java.util.UUID

data class ClaimedDeviceActivationEvaluation(
  val activationId: DeviceActivationId,
  val evaluatedAt: Instant,
  val claimToken: UUID,
)
