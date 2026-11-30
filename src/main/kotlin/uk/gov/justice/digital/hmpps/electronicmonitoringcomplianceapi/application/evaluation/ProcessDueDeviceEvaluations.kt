package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.evaluation

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.evaluation.DeviceActivationEvaluationSchedule
import java.time.Clock
import java.time.Duration

@Service
class ProcessDueDeviceEvaluations(
  private val evaluationSchedule: DeviceActivationEvaluationSchedule,
  private val evaluator: DeviceActivationEvaluator,
  private val clock: Clock,
) {
  fun execute() {
    val claims = evaluationSchedule.claimDue(
      limit = 100,
      leaseUntil = clock.instant().plus(Duration.ofMinutes(2)),
    )

    log.info("Claimed {} device activations for evaluation", claims.size)

    claims.forEach { claim ->
      try {
        evaluator.evaluate(
          activationId = claim.activationId,
          evaluatedAt = claim.evaluatedAt,
        )

        val completed = evaluationSchedule.complete(
          claim = claim,
          nextEvaluationAt = claim.evaluatedAt.plusSeconds(60),
        )

        if (!completed) {
          log.warn(
            "Could not complete evaluation claim for activation {}",
            claim.activationId.value,
          )
        } else {
          log.info(
            "Completed evaluation claim for activation {}",
            claim.activationId.value,
          )
        }
      } catch (exception: Exception) {
        log.error(
          "Evaluation failed for activation {}",
          claim.activationId.value,
          exception,
        )

        evaluationSchedule.release(
          claim = claim,
        )
      }
    }
  }

  private companion object {
    private val log =
      LoggerFactory.getLogger(ProcessDueDeviceEvaluations::class.java)
  }
}
