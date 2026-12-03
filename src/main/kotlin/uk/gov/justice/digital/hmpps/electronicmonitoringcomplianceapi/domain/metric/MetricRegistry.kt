package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric

class MetricRegistry(
  metrics: List<Metric>,
) {
  private val metricsById = metrics.associateBy { it.id }

  init {
    require(metricsById.size == metrics.size) {
      "Duplicate metric IDs are not permitted"
    }
  }

  fun getAll(): List<Metric> = metricsById.values.toList()

  fun findById(id: MetricId): Metric? = metricsById[id]
}
