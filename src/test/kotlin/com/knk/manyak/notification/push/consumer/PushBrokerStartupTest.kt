package com.knk.manyak.notification.push.consumer

import com.knk.manyak.notification.NotificationApplication
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.boot.builder.SpringApplicationBuilder

// 배포 프로필은 수신 브로커의 기본값이 없다. 빠지거나 틀리면 아무것도 받지 않는 채로 뜨는 대신 기동에 실패한다.
class PushBrokerStartupTest {
    @ParameterizedTest
    @ValueSource(strings = ["dev", "prod"])
    fun `dev와 prod에서 브로커 값이 없으면 기동에 실패한다`(profile: String) {
        assertThatThrownBy { start("--spring.profiles.active=$profile") }
            .hasRootCauseMessage("MANYAK_PUSH_BROKER가 필요합니다(kafka 또는 sqs). 현재 값: ''")
    }

    @ParameterizedTest
    @ValueSource(strings = ["kafak", "rabbitmq", " "])
    fun `브로커 값이 kafka나 sqs가 아니면 기동에 실패한다`(broker: String) {
        assertThatThrownBy { start("--spring.profiles.active=prod", "--manyak.push.broker=$broker") }
            .hasRootCauseMessage("MANYAK_PUSH_BROKER가 필요합니다(kafka 또는 sqs). 현재 값: '$broker'")
    }

    private fun start(vararg args: String) {
        SpringApplicationBuilder(NotificationApplication::class.java)
            .run("--server.port=0", "--spring.cloud.aws.sqs.enabled=false", "--spring.data.redis.port=1",
                "--spring.kafka.bootstrap-servers=127.0.0.1:1", *args)
            .close()
    }
}
