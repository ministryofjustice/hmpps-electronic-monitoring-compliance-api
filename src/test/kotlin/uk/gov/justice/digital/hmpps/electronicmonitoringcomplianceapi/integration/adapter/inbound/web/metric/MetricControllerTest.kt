package uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.integration.adapter.inbound.web.metric

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivation
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.activation.DeviceActivationStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.metric.metrics.BatteryPercentageMetric
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEvent
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceEventStore
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.DeviceId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.domain.telemetry.EventId
import uk.gov.justice.digital.hmpps.electronicmonitoringcomplianceapi.integration.IntegrationTestBase
import java.time.Instant

class MetricControllerTest : IntegrationTestBase() {

  @Autowired
  private lateinit var activationStore: DeviceActivationStore

  @Autowired
  private lateinit var eventStore: DeviceEventStore

  private val activationId = DeviceActivationId(90001L)
  private val deviceId = DeviceId(90001L)

  private val from = Instant.parse("2026-12-03T10:00:00Z")
  private val to = from.plusSeconds(180)

  @BeforeEach
  fun setUp() {
    activationStore.upsert(
      DeviceActivation(
        id = activationId,
        deviceId = deviceId,
        activationDate = from,
        deactivationDate = null,
      ),
    )

    eventStore.saveAll(
      listOf(
        createEvent(
          id = 90001L,
          timestamp = from.plusSeconds(10),
          percentage = 25L,
        ),
        createEvent(
          id = 90002L,
          timestamp = from.plusSeconds(130),
          percentage = 20L,
        ),
      ),
    )
  }

  @Test
  fun `it should list available metrics`() {
    webTestClient.get()
      .uri("/v1/metrics")
      .headers(setAuthorisation())
      .exchange()
      .expectStatus().isOk
      .expectBody()
      .jsonPath("$[0].id")
      .isEqualTo("battery-percentage")
      .jsonPath("$[0].name")
      .isEqualTo("Battery percentage")
      .jsonPath("$[0].unit")
      .isEqualTo("PERCENTAGE")
      .jsonPath("$[0].dimensions[0].name")
      .isEqualTo("activationId")
      .jsonPath("$[0].dimensions[0].displayName")
      .isEqualTo("Device activation ID")
  }

  @Test
  fun `it should return raw metric datapoints`() {
    requestMetric()
      .expectStatus().isOk
      .expectBody()
      .json(
        """
        {
          "metricId": "battery-percentage",
          "activationId": 90001,
          "unit": "PERCENTAGE",
          "from": "2026-12-03T10:00:00Z",
          "to": "2026-12-03T10:03:00Z",
          "period": null,
          "datapoints": [
            {
              "timestamp": "2026-12-03T10:00:10Z",
              "value": 25.0
            },
            {
              "timestamp": "2026-12-03T10:02:10Z",
              "value": 20.0
            }
          ]
        }
        """.trimIndent(),
      )
  }

  @Test
  fun `it should return sampled metric datapoints including missing values`() {
    requestMetric(period = "PT1M")
      .expectStatus().isOk
      .expectBody()
      .json(
        """
        {
          "metricId": "battery-percentage",
          "activationId": 90001,
          "unit": "PERCENTAGE",
          "from": "2026-12-03T10:00:00Z",
          "to": "2026-12-03T10:03:00Z",
          "period": "PT1M",
          "datapoints": [
            {
              "timestamp": "2026-12-03T10:00:00Z",
              "value": 25.0
            },
            {
              "timestamp": "2026-12-03T10:01:00Z",
              "value": null
            },
            {
              "timestamp": "2026-12-03T10:02:00Z",
              "value": 20.0
            }
          ]
        }
        """.trimIndent(),
      )
  }

  @Test
  fun `it should return not found for an unknown metric`() {
    requestMetric(metricId = "unknown")
      .expectStatus().isNotFound
  }

  @Test
  fun `it should return not found for an unknown activation`() {
    requestMetric(activationId = 999999L)
      .expectStatus().isNotFound
  }

  @Test
  fun `it should reject an invalid period`() {
    requestMetric(period = "invalid")
      .expectStatus().isBadRequest
  }

  @Test
  fun `it should reject a period shorter than one minute`() {
    requestMetric(period = "PT30S")
      .expectStatus().isBadRequest
  }

  @Test
  fun `it should reject a reversed time range`() {
    requestMetric(
      from = to.toString(),
      to = from.toString(),
    ).expectStatus().isBadRequest
  }

  @Test
  fun `it should reject an invalid timestamp`() {
    requestMetric(from = "invalid")
      .expectStatus().isBadRequest
  }

  @Test
  fun `it should reject a missing activation id`() {
    webTestClient.get()
      .uri { builder ->
        builder
          .path("/v1/metrics/battery-percentage")
          .queryParam("from", from.toString())
          .queryParam("to", to.toString())
          .build()
      }
      .headers(setAuthorisation())
      .exchange()
      .expectStatus().isBadRequest
  }

  @Test
  fun `it should reject unauthenticated requests`() {
    webTestClient.get()
      .uri("/v1/metrics")
      .exchange()
      .expectStatus().isUnauthorized
  }

  private fun requestMetric(
    metricId: String = "battery-percentage",
    activationId: Long = this.activationId.value,
    from: String = this.from.toString(),
    to: String = this.to.toString(),
    period: String? = null,
  ) = webTestClient.get()
    .uri { builder ->
      builder
        .path("/v1/metrics/{metricId}")
        .queryParam("activationId", activationId)
        .queryParam("from", from)
        .queryParam("to", to)

      if (period != null) {
        builder.queryParam("period", period)
      }

      builder.build(metricId)
    }
    .headers(setAuthorisation())
    .exchange()

  private fun createEvent(
    id: Long,
    timestamp: Instant,
    percentage: Long,
  ) = DeviceEvent(
    id = EventId(id),
    deviceId = deviceId,
    recordedDate = timestamp,
    startDate = timestamp,
    statusFlags = percentage,
    typeCode = BatteryPercentageMetric.EVENT_TYPE,
  )
}
