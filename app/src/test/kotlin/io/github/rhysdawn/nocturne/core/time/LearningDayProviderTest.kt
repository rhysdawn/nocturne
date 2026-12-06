package io.github.rhysdawn.nocturne.core.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LearningDayProviderTest {

    private fun providerAt(dateTime: String, boundary: Int = 4): LearningDayProvider {
        val instant = LocalDateTime.parse(dateTime).atZone(ZoneId.of("Asia/Shanghai")).toInstant()
        return LearningDayProvider(Clock.fixed(instant, ZoneId.of("Asia/Shanghai"))).apply {
            updateBoundaryHour(boundary)
        }
    }

    @Test
    fun `0 点到 4 点之间算前一天`() {
        val provider = providerAt("2026-12-06T02:30:00")
        assertEquals(java.time.LocalDate.of(2026, 12, 5), provider.today())
        assertTrue(provider.isBeforeBoundary())
    }

    @Test
    fun `4 点整进入新学习日`() {
        val provider = providerAt("2026-12-06T04:00:00")
        assertEquals(java.time.LocalDate.of(2026, 12, 6), provider.today())
        assertFalse(provider.isBeforeBoundary())
    }

    @Test
    fun `边界小时可配置`() {
        val provider = providerAt("2026-12-06T05:30:00", boundary = 6)
        assertEquals(java.time.LocalDate.of(2026, 12, 5), provider.today())
    }

    @Test
    fun `距离下一个边界的毫秒数正确`() {
        val provider = providerAt("2026-12-06T03:00:00")
        assertEquals(60 * 60 * 1000L, provider.millisUntilNextBoundary())
    }

    @Test
    fun `边界值被限制在 0 到 6`() {
        val provider = providerAt("2026-12-06T12:00:00")
        provider.updateBoundaryHour(99)
        assertEquals(6, provider.boundaryHour)
        provider.updateBoundaryHour(-5)
        assertEquals(0, provider.boundaryHour)
    }
}
