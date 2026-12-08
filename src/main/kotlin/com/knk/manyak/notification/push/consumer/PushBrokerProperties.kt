package com.knk.manyak.notification.push.consumer

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 수신 브로커(KNK-2426). 리스너는 @ConditionalOnProperty로 이 값을 보고 뜨므로, 틀린 값이면 아무것도 받지 않는 채로 기동한다.
 * dev와 prod 프로필은 기본값이 없어(application.yml) 변수가 빠지면 빈 값이 되고 여기서 기동에 실패한다.
 * 프로필이 없으면 값이 없고(null) 리스너 없이 뜬다. 비교는 @ConditionalOnProperty처럼 대소문자를 가리지 않는다.
 */
@ConfigurationProperties("manyak.push")
data class PushBrokerProperties(val broker: String? = null) {
    init {
        require(broker == null || BROKERS.any { it.equals(broker, ignoreCase = true) }) {
            "MANYAK_PUSH_BROKER가 필요합니다(kafka 또는 sqs). 현재 값: '$broker'"
        }
    }

    private companion object {
        val BROKERS = listOf("kafka", "sqs")
    }
}
