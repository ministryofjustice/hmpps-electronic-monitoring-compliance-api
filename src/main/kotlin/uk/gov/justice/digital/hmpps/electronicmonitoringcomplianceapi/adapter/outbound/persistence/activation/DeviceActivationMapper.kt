package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.outbound.persistence.activation

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivation
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId

@Component
class DeviceActivationMapper {
  fun toDomain(
    entity: DeviceActivationEntity,
  ): DeviceActivation = DeviceActivation(
    id = DeviceActivationId(entity.id),
    deviceId = DeviceId(entity.deviceId),
    activationDate = entity.activationDate,
    deactivationDate = entity.deactivationDate,
  )
}
