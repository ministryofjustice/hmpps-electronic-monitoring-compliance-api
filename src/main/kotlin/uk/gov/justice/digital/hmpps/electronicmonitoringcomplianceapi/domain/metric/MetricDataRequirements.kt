package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

data class MetricDataRequirements(
  val eventTypeCodes: Set<String>,
  val requiresPreviousEvent: Boolean = false,
)
