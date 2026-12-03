package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.application.metric

import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId

class MetricActivationNotFoundException(
  id: DeviceActivationId,
) : RuntimeException("Activation ${id.value} not found")
