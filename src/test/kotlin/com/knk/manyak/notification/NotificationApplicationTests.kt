package com.knk.manyak.notification

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.env.Environment
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

// 브로커는 기본값이 없어 준다(KNK-2426). 프로필이 없으면 SQS 자동 구성이 꺼져 있어 sqs 리스너는 받지 않는 빈으로만 남는다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["manyak.push.broker=sqs", "manyak.push.queue-url=https://sqs.ap-northeast-2.amazonaws.com/123456789012/push"])
class NotificationApplicationTests {
    @Autowired
    private lateinit var environment: Environment

    @Test
    fun `OTLP 메트릭 내보내기는 기본으로 비활성화된다`() {
        assertThat(environment.getProperty("management.otlp.metrics.export.enabled", Boolean::class.javaObjectType))
            .isEqualTo(false)
    }

    @LocalServerPort
    private var port: Int = 0

    @Test
    fun `컨텍스트가 로드되고 헬스체크가 UP을 반환한다`() {
        val request = HttpRequest.newBuilder(URI("http://localhost:$port/actuator/health")).GET().build()
        val response = HttpClient.newHttpClient().use { client ->
            client.send(request, HttpResponse.BodyHandlers.ofString())
        }
        assertThat(response.statusCode()).isEqualTo(200)
        assertThat(response.body()).isEqualTo("""{"status":"UP"}""")
    }
}
