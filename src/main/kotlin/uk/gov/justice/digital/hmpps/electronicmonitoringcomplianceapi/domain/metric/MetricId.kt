package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

@JvmInline
value class MetricId(val value: String) {
  init {
    require(value.isNotBlank()) {
      "Metric ID must not be blank"
    }
  }
}
