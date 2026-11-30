
package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.testutils

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation.ClaimedDeviceActivationEvaluation
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation.DeviceActivationEvaluationSchedule
import java.time.Instant
import java.util.UUID

class FakeDeviceActivationEvaluationSchedule(
  var now: Instant = Instant.parse("2026-09-22T10:00:00Z"),
) : DeviceActivationEvaluationSchedule {

  val registered = linkedMapOf<DeviceActivationId, Instant>()
  private val claims =
    mutableMapOf<DeviceActivationId, Pair<UUID, Instant>>()

  override fun register(
    activationId: DeviceActivationId,
    firstEvaluationAt: Instant,
  ) {
    registered.putIfAbsent(activationId, firstEvaluationAt)
  }

  override fun cancel(activationId: DeviceActivationId) {
    registered.remove(activationId)
    claims.remove(activationId)
  }

  override fun claimDue(
    limit: Int,
    leaseUntil: Instant,
  ): List<ClaimedDeviceActivationEvaluation> {
    require(limit > 0)

    val token = UUID.randomUUID()

    return registered.entries
      .filter { (_, scheduledFor) -> scheduledFor <= now }
      .filter { (id, _) ->
        claims[id]?.second?.let { it <= now } ?: true
      }
      .sortedWith(
        compareBy(
          { it.value },
          { it.key.value },
        ),
      )
      .take(limit)
      .map { (id, scheduledFor) ->
        claims[id] = token to leaseUntil

        ClaimedDeviceActivationEvaluation(
          activationId = id,
          evaluatedAt = scheduledFor,
          claimToken = token,
        )
      }
  }

  override fun complete(
    claim: ClaimedDeviceActivationEvaluation,
    nextEvaluationAt: Instant,
  ): Boolean {
    if (!ownsClaim(claim)) return false

    registered[claim.activationId] = nextEvaluationAt
    claims.remove(claim.activationId)
    return true
  }

  override fun release(
    claim: ClaimedDeviceActivationEvaluation,
  ): Boolean {
    if (!ownsClaim(claim)) return false

    claims.remove(claim.activationId)
    return true
  }

  private fun ownsClaim(
    claim: ClaimedDeviceActivationEvaluation,
  ): Boolean {
    if (!registered.containsKey(claim.activationId)) return false

    val (token, leaseUntil) =
      claims[claim.activationId] ?: return false

    return token == claim.claimToken && leaseUntil > now
  }
}
