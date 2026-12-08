package com.knk.manyak.notification

import com.knk.manyak.notification.push.consumer.ConsumerTimingProperties
import com.knk.manyak.notification.push.consumer.PushBrokerProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@EnableConfigurationProperties(ConsumerTimingProperties::class, PushBrokerProperties::class)
@SpringBootApplication
class NotificationApplication

fun main(args: Array<String>) {
    runApplication<NotificationApplication>(*args)
}
