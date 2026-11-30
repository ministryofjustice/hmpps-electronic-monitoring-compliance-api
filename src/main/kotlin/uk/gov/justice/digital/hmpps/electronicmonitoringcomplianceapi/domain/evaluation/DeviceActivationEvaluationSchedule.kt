package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import java.time.Instant

interface DeviceActivationEvaluationSchedule {
  fun register(activationId: DeviceActivationId, firstEvaluationAt: Instant)

  fun cancel(activationId: DeviceActivationId)

  fun claimDue(
    limit: Int,
    leaseUntil: Instant,
  ): List<ClaimedDeviceActivationEvaluation>

  fun complete(
    claim: ClaimedDeviceActivationEvaluation,
    nextEvaluationAt: Instant,
  ): Boolean

  fun release(
    claim: ClaimedDeviceActivationEvaluation,
  ): Boolean
}
