package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.adapter.outbound.persistence.activation

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivation
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationStore

@Component
class DeviceActivationPersistenceAdapter(
  private val repository: DeviceActivationRepository,
  private val mapper: DeviceActivationMapper,
) : DeviceActivationStore {

  @Transactional
  override fun upsert(activation: DeviceActivation) {
    repository.upsert(
      id = activation.id.value,
      deviceId = activation.deviceId.value.toLong(),
      activationDate = activation.activationDate,
      deactivationDate = activation.deactivationDate,
    )
  }

  override fun findById(
    id: DeviceActivationId,
  ): DeviceActivation? = repository.findById(id.value)
    .orElse(null)
    ?.let { mapper.toDomain(it) }
}
