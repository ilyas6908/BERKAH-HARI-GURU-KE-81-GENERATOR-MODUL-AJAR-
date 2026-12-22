package com.example

import com.example.data.analytics.DraftProgressItem
import com.example.data.analytics.ProgressAnalyticsCalculator
import com.example.data.analytics.ProgressDocFilter
import com.example.data.analytics.ProgressTimeRange
import com.example.data.model.DocType
import com.example.data.model.TeachingDocument
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ProgressAnalyticsCalculatorTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun millisFor(year: Int, monthZeroBased: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance(utc).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `compute seven days aggregates plans created and drafts by day and filters RPP vs LKPD`() {
        val nowMillis = millisFor(2026, Calendar.NOVEMBER, 25, 14)
        val twoDaysAgo = millisFor(2026, Calendar.NOVEMBER, 23, 9)
        val todayMorning = millisFor(2026, Calendar.NOVEMBER, 25, 8)

        val docs = listOf(
            TeachingDocument(
                id = "rpp1",
                docType = DocType.MODUL_AJAR.name,
                title = "RPP Ekosistem",
                subject = "IPA",
                createdAt = Timestamp(todayMorning / 1000L, 0),
                starred = true
            ),
            TeachingDocument(
                id = "lkpd1",
                docType = DocType.LKPD.name,
                title = "LKPD Siklus Air",
                subject = "IPA",
                createdAt = Timestamp(twoDaysAgo / 1000L, 0)
            ),
            TeachingDocument(
                id = "asesmen1",
                docType = DocType.ASESMEN.name,
                title = "Rubrik Asesmen",
                subject = "IPA",
                createdAt = Timestamp(todayMorning / 1000L, 0)
            )
        )

        val drafts = listOf(
            DraftProgressItem(
                id = "draft_rpp",
                docType = DocType.MODUL_AJAR,
                title = "Draf RPP Energi",
                subject = "IPA",
                updatedAtMillis = todayMorning,
                sourceLabel = "Studio RPP+"
            ),
            DraftProgressItem(
                id = "draft_lkpd",
                docType = DocType.LKPD,
                title = "Draf LKPD Fotosintesis",
                subject = "IPA",
                updatedAtMillis = twoDaysAgo,
                sourceLabel = "LKPD Pro+"
            )
        )

        val rppAndLkpd = ProgressAnalyticsCalculator.compute(
            docs = docs,
            activeDrafts = drafts,
            timeRange = ProgressTimeRange.SEVEN_DAYS,
            docFilter = ProgressDocFilter.RPP_AND_LKPD,
            nowMillis = nowMillis,
            timeZone = utc
        )

        assertEquals(7, rppAndLkpd.buckets.size)
        assertEquals(2, rppAndLkpd.plansCreatedTotal)
        assertEquals(2, rppAndLkpd.draftsTotal)
        assertEquals(1, rppAndLkpd.rppCreatedTotal)
        assertEquals(1, rppAndLkpd.lkpdCreatedTotal)
        assertEquals(1, rppAndLkpd.otherDocsTotal)
        assertEquals(50, rppAndLkpd.completionRatePercent)
        assertEquals(1, rppAndLkpd.buckets.last().plansCreatedCount)
        assertEquals(1, rppAndLkpd.buckets.last().draftsCount)
        assertEquals(1, rppAndLkpd.buckets[4].plansCreatedCount)
        assertEquals(1, rppAndLkpd.buckets[4].draftsCount)

        val allDocs = ProgressAnalyticsCalculator.compute(
            docs = docs,
            activeDrafts = drafts,
            timeRange = ProgressTimeRange.SEVEN_DAYS,
            docFilter = ProgressDocFilter.ALL_DOCS,
            nowMillis = nowMillis,
            timeZone = utc
        )
        assertEquals(3, allDocs.plansCreatedTotal)

        val lkpdOnly = ProgressAnalyticsCalculator.compute(
            docs = docs,
            activeDrafts = drafts,
            timeRange = ProgressTimeRange.SEVEN_DAYS,
            docFilter = ProgressDocFilter.LKPD_ONLY,
            nowMillis = nowMillis,
            timeZone = utc
        )
        assertEquals(1, lkpdOnly.plansCreatedTotal)
        assertEquals(1, lkpdOnly.draftsTotal)
    }

    @Test
    fun `compute weekly and monthly buckets span expected intervals and handle empty inputs`() {
        val nowMillis = millisFor(2026, Calendar.NOVEMBER, 25, 14)

        val emptyWeekly = ProgressAnalyticsCalculator.compute(
            docs = emptyList(),
            activeDrafts = emptyList(),
            timeRange = ProgressTimeRange.FOUR_WEEKS,
            docFilter = ProgressDocFilter.RPP_AND_LKPD,
            nowMillis = nowMillis,
            timeZone = utc
        )
        assertEquals(4, emptyWeekly.buckets.size)
        assertEquals(0, emptyWeekly.plansCreatedTotal)
        assertEquals(0, emptyWeekly.draftsTotal)
        assertEquals(0, emptyWeekly.completionRatePercent)
        assertTrue(emptyWeekly.breakdownByType.isEmpty())

        val lastMonth = millisFor(2026, Calendar.OCTOBER, 12, 10)
        val docs = listOf(
            TeachingDocument(
                id = "oct1",
                docType = DocType.MODUL_AJAR.name,
                title = "RPP Oktober",
                subject = "Matematika",
                createdAt = Timestamp(lastMonth / 1000L, 0)
            )
        )
        val monthly = ProgressAnalyticsCalculator.compute(
            docs = docs,
            activeDrafts = emptyList(),
            timeRange = ProgressTimeRange.SIX_MONTHS,
            docFilter = ProgressDocFilter.RPP_ONLY,
            nowMillis = nowMillis,
            timeZone = utc
        )
        assertEquals(6, monthly.buckets.size)
        assertEquals(1, monthly.buckets[4].plansCreatedCount)
        assertEquals(0, monthly.buckets[5].plansCreatedCount)
        assertEquals(100, monthly.completionRatePercent)
    }
}
