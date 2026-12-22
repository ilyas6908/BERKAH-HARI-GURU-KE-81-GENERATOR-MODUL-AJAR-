package com.example.data.analytics

import com.example.data.model.DocType
import com.example.data.model.TeachingDocument
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ProgressTimeRange(
    val label: String,
    val subtitle: String,
    val bucketCount: Int
) {
    SEVEN_DAYS("7 Hari", "Aktivitas harian 7 hari terakhir", 7),
    FOUR_WEEKS("4 Minggu", "Tren mingguan 4 pekan terakhir", 4),
    SIX_MONTHS("6 Bulan", "Tren bulanan 6 bulan terakhir", 6)
}

enum class ProgressDocFilter(val label: String) {
    RPP_AND_LKPD("RPP+ & LKPD"),
    RPP_ONLY("RPP+ / Modul Ajar"),
    LKPD_ONLY("LKPD"),
    ALL_DOCS("Semua Perangkat");

    fun matches(docType: DocType): Boolean = when (this) {
        RPP_AND_LKPD -> docType == DocType.MODUL_AJAR || docType == DocType.LKPD
        RPP_ONLY -> docType == DocType.MODUL_AJAR
        LKPD_ONLY -> docType == DocType.LKPD
        ALL_DOCS -> true
    }
}

enum class ProgressChartStyle(val label: String) {
    GROUPED_BAR("Grafik Batang"),
    LINE_AREA("Grafik Garis")
}

data class DraftProgressItem(
    val id: String,
    val docType: DocType,
    val title: String,
    val subject: String,
    val updatedAtMillis: Long,
    val sourceLabel: String
)

data class ProgressTimeBucket(
    val key: String,
    val label: String,
    val fullRangeLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val plansCreatedCount: Int,
    val draftsCount: Int,
    val rppCreatedCount: Int,
    val lkpdCreatedCount: Int
)

data class DocTypeBreakdownItem(
    val docType: DocType,
    val count: Int,
    val percentage: Float
)

data class ProgressAnalyticsSnapshot(
    val timeRange: ProgressTimeRange,
    val docFilter: ProgressDocFilter,
    val plansCreatedTotal: Int,
    val draftsTotal: Int,
    val plansCreatedInRange: Int,
    val draftsInRange: Int,
    val rppCreatedTotal: Int,
    val lkpdCreatedTotal: Int,
    val otherDocsTotal: Int,
    val starredTotal: Int,
    val completionRatePercent: Int,
    val buckets: List<ProgressTimeBucket>,
    val breakdownByType: List<DocTypeBreakdownItem>,
    val activeDrafts: List<DraftProgressItem>,
    val recentCreatedDocs: List<TeachingDocument>
)

object ProgressAnalyticsCalculator {

    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    fun compute(
        docs: List<TeachingDocument>,
        activeDrafts: List<DraftProgressItem>,
        timeRange: ProgressTimeRange = ProgressTimeRange.SEVEN_DAYS,
        docFilter: ProgressDocFilter = ProgressDocFilter.RPP_AND_LKPD,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): ProgressAnalyticsSnapshot {
        val filteredDocs = docs.filter { docFilter.matches(it.safeDocType()) }
        val filteredDrafts = activeDrafts.filter { docFilter.matches(it.docType) }
            .sortedByDescending { it.updatedAtMillis }

        val rawBuckets = buildEmptyBuckets(timeRange, nowMillis, timeZone)

        val mutableBuckets = rawBuckets.map { bucket ->
            var plans = 0
            var rpp = 0
            var lkpd = 0
            filteredDocs.forEach { doc ->
                val tsMillis = (doc.createdAt ?: doc.updatedAt)?.toDate()?.time ?: nowMillis
                if (tsMillis in bucket.startMillis..bucket.endMillis) {
                    plans++
                    when (doc.safeDocType()) {
                        DocType.MODUL_AJAR -> rpp++
                        DocType.LKPD -> lkpd++
                        else -> Unit
                    }
                }
            }
            val draftsInBucket = filteredDrafts.count { draft ->
                draft.updatedAtMillis in bucket.startMillis..bucket.endMillis
            }
            bucket.copy(
                plansCreatedCount = plans,
                draftsCount = draftsInBucket,
                rppCreatedCount = rpp,
                lkpdCreatedCount = lkpd
            )
        }

        val rppTotal = docs.count { it.safeDocType() == DocType.MODUL_AJAR }
        val lkpdTotal = docs.count { it.safeDocType() == DocType.LKPD }
        val otherTotal = docs.size - rppTotal - lkpdTotal
        val starredTotal = filteredDocs.count { it.starred }

        val plansCreatedTotal = filteredDocs.size
        val draftsTotal = filteredDrafts.size
        val combinedTotal = plansCreatedTotal + draftsTotal
        val completionRatePercent = if (combinedTotal > 0) {
            ((plansCreatedTotal * 100f) / combinedTotal).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val breakdownSource = if (docFilter == ProgressDocFilter.ALL_DOCS) docs else filteredDocs
        val breakdownDenominator = breakdownSource.size.coerceAtLeast(1)
        val breakdownByType = breakdownSource
            .groupingBy { it.safeDocType() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { (type, count) ->
                DocTypeBreakdownItem(
                    docType = type,
                    count = count,
                    percentage = (count.toFloat() / breakdownDenominator.toFloat()).coerceIn(0f, 1f)
                )
            }

        val recentDocs = filteredDocs
            .sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
            .take(5)

        return ProgressAnalyticsSnapshot(
            timeRange = timeRange,
            docFilter = docFilter,
            plansCreatedTotal = plansCreatedTotal,
            draftsTotal = draftsTotal,
            plansCreatedInRange = mutableBuckets.sumOf { it.plansCreatedCount },
            draftsInRange = mutableBuckets.sumOf { it.draftsCount },
            rppCreatedTotal = rppTotal,
            lkpdCreatedTotal = lkpdTotal,
            otherDocsTotal = otherTotal,
            starredTotal = starredTotal,
            completionRatePercent = completionRatePercent,
            buckets = mutableBuckets,
            breakdownByType = breakdownByType,
            activeDrafts = filteredDrafts,
            recentCreatedDocs = recentDocs
        )
    }

    private fun buildEmptyBuckets(
        timeRange: ProgressTimeRange,
        nowMillis: Long,
        timeZone: TimeZone
    ): List<ProgressTimeBucket> {
        return when (timeRange) {
            ProgressTimeRange.SEVEN_DAYS -> buildDailyBuckets(nowMillis, timeZone)
            ProgressTimeRange.FOUR_WEEKS -> buildWeeklyBuckets(nowMillis, timeZone)
            ProgressTimeRange.SIX_MONTHS -> buildMonthlyBuckets(nowMillis, timeZone)
        }
    }

    private fun buildDailyBuckets(nowMillis: Long, timeZone: TimeZone): List<ProgressTimeBucket> {
        val shortFmt = SimpleDateFormat("dd/MM", idLocale).apply { this.timeZone = timeZone }
        val fullFmt = SimpleDateFormat("EEEE, dd MMM yyyy", idLocale).apply { this.timeZone = timeZone }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }

        val buckets = ArrayList<ProgressTimeBucket>(7)
        for (daysAgo in 6 downTo 0) {
            val startCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                setToStartOfDay()
            }
            val endCal = (startCal.clone() as Calendar).apply {
                setToEndOfDay()
            }
            val date = Date(startCal.timeInMillis)
            val label = if (daysAgo == 0) "Hari Ini" else shortFmt.format(date)
            val fullLabel = if (daysAgo == 0) {
                "Hari Ini (${fullFmt.format(date)})"
            } else {
                fullFmt.format(date)
            }
            buckets.add(
                ProgressTimeBucket(
                    key = keyFmt.format(date),
                    label = label,
                    fullRangeLabel = fullLabel,
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    plansCreatedCount = 0,
                    draftsCount = 0,
                    rppCreatedCount = 0,
                    lkpdCreatedCount = 0
                )
            )
        }
        return buckets
    }

    private fun buildWeeklyBuckets(nowMillis: Long, timeZone: TimeZone): List<ProgressTimeBucket> {
        val spanFmt = SimpleDateFormat("dd MMM", idLocale).apply { this.timeZone = timeZone }
        val buckets = ArrayList<ProgressTimeBucket>(4)
        for (weeksAgo in 3 downTo 0) {
            val endDaysAgo = weeksAgo * 7
            val startDaysAgo = endDaysAgo + 6
            val startCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -startDaysAgo)
                setToStartOfDay()
            }
            val endCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -endDaysAgo)
                setToEndOfDay()
            }
            val label = when (weeksAgo) {
                0 -> "Mg Ini"
                1 -> "Mg Lalu"
                else -> "Mg -$weeksAgo"
            }
            val fullLabel = "${spanFmt.format(Date(startCal.timeInMillis))} – ${spanFmt.format(Date(endCal.timeInMillis))}"
            buckets.add(
                ProgressTimeBucket(
                    key = "week_${4 - weeksAgo}",
                    label = label,
                    fullRangeLabel = fullLabel,
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    plansCreatedCount = 0,
                    draftsCount = 0,
                    rppCreatedCount = 0,
                    lkpdCreatedCount = 0
                )
            )
        }
        return buckets
    }

    private fun buildMonthlyBuckets(nowMillis: Long, timeZone: TimeZone): List<ProgressTimeBucket> {
        val shortFmt = SimpleDateFormat("MMM", idLocale).apply { this.timeZone = timeZone }
        val fullFmt = SimpleDateFormat("MMMM yyyy", idLocale).apply { this.timeZone = timeZone }
        val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US).apply { this.timeZone = timeZone }

        val buckets = ArrayList<ProgressTimeBucket>(6)
        for (monthsAgo in 5 downTo 0) {
            val startCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -monthsAgo)
                setToStartOfDay()
            }
            val endCal = (startCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                setToEndOfDay()
            }
            val date = Date(startCal.timeInMillis)
            buckets.add(
                ProgressTimeBucket(
                    key = keyFmt.format(date),
                    label = shortFmt.format(date),
                    fullRangeLabel = fullFmt.format(date),
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    plansCreatedCount = 0,
                    draftsCount = 0,
                    rppCreatedCount = 0,
                    lkpdCreatedCount = 0
                )
            )
        }
        return buckets
    }

    private fun Calendar.setToStartOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun Calendar.setToEndOfDay() {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
}
