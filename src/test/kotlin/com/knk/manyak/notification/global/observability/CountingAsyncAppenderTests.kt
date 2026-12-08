package com.knk.manyak.notification.global.observability

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.LoggerContext
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.classic.util.LogbackMDCAdapter
import ch.qos.logback.core.AppenderBase
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class CountingAsyncAppenderTests {

    private val context = LoggerContext().apply { mdcAdapter = LogbackMDCAdapter() }
    private val gate = CountDownLatch(1)
    private val sink = object : AppenderBase<ILoggingEvent>() {
        val events = CopyOnWriteArrayList<ILoggingEvent>()
        override fun append(event: ILoggingEvent) {
            if (gate.count > 0) gate.await() // stop()의 인터럽트로 풀린 뒤의 이벤트를 잃지 않게 한다
            events += event
        }
    }.apply { this.context = this@CountingAsyncAppenderTests.context; start() }
    private val async = CountingAsyncAppender().apply {
        this.context = this@CountingAsyncAppenderTests.context
        queueSize = 4
        discardingThreshold = 0
        isNeverBlock = true
        addAppender(sink)
        start()
    }
    private val logger = context.getLogger("test").apply { addAppender(async) }

    @Test
    fun `출력이 막혀 큐가 차면 기다리지 않고 버리며 풀린 뒤 버린 건수를 경고한다`() {
        repeat(100) { logger.info("line {}", it) }
        gate.countDown()
        awaitQueueDrained()
        logger.info("after")
        async.stop()

        assertDroppedReported(100)
        assertThat(sink.events.last().message).isEqualTo("after")
    }

    @Test
    fun `버린 뒤 다음 로그 없이 종료해도 버린 건수를 한 번 경고한다`() {
        repeat(100) { logger.info("line {}", it) }
        gate.countDown()
        awaitQueueDrained()
        async.stop()
        async.stop()

        assertDroppedReported(100)
    }

    private fun awaitQueueDrained() {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (async.numberOfElementsInQueue > 0) {
            check(System.nanoTime() < deadline) { "10초 안에 큐가 비지 않았다" }
            Thread.sleep(10)
        }
    }

    private fun assertDroppedReported(total: Int) {
        val lines = sink.events.filter { it.message == "line {}" }
        // 작업 스레드가 막히기 전에 큐를 한 번 더 비우면 경고가 두 번 나올 수 있다. 합계로 본다.
        // 합계가 total을 넘으면 같은 건수를 두 번 보고한 것이다.
        val warnings = sink.events.filter { it.message.startsWith("표준 출력 큐가 가득 차") }
        assertThat(warnings).isNotEmpty()
        assertThat(lines.size + warnings.sumOf { it.argumentArray[0] as Long }).isEqualTo(total.toLong())
        assertThat(warnings).allSatisfy {
            assertThat(it.level).isEqualTo(Level.WARN)
            assertThat(it.loggerName).isEqualTo(CountingAsyncAppender::class.java.name)
            assertThat(it.mdcPropertyMap).isEmpty()
        }
    }
}
