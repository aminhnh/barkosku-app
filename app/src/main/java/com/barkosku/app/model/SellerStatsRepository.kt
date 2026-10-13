package com.barkosku.app.model

import com.barkosku.app.data.supabase
import com.barkosku.app.data.toChartDayLabel
import com.barkosku.app.data.toChartHourBucketLabel
import com.barkosku.app.data.toChartMonthLabel
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@Serializable
data class SellerAdStats(
    @SerialName("sold_count") val soldCount: Int = 0,
    @SerialName("sold_revenue") val soldRevenue: Long = 0,
    @SerialName("active_count") val activeCount: Int = 0,
    @SerialName("active_potential_revenue") val activePotentialRevenue: Long = 0,
    @SerialName("favorited_items_count") val favoritedItemsCount: Int = 0,
    @SerialName("total_views") val totalViews: Int = 0,
)

@Serializable
data class SellerPublicStats(
    @SerialName("sold_count") val soldCount: Int = 0,
    @SerialName("avg_rating") val avgRating: Double? = null,
    @SerialName("review_count") val reviewCount: Int = 0,
)

@Serializable
private data class SellerPublicStatsParams(@SerialName("p_seller_id") val sellerId: String)

@Serializable
private data class HourBucketRow(@SerialName("hour_bucket") val hourBucket: Int, val count: Int)

@Serializable
private data class DateBucketRow(@SerialName("day_date") val dayDate: String, val count: Int)

@Serializable
private data class MonthBucketRow(@SerialName("month_start") val monthStart: String, val count: Int)

@Serializable
private data class DaysParam(@SerialName("p_days") val days: Int)

@Serializable
private data class MonthsParam(@SerialName("p_months") val months: Int)

data class TrendPoint(val label: String, val value: Float)

@Serializable
data class SellerStatistikSummary(
    @SerialName("sold_count") val soldCount: Int = 0,
    @SerialName("sold_revenue") val soldRevenue: Long = 0,
    @SerialName("view_count") val viewCount: Int = 0,
    @SerialName("unique_visitor_count") val uniqueVisitorCount: Int = 0,
)

@Serializable
private data class StatistikSummaryParams(
    @SerialName("p_range_start") val rangeStart: String? = null,
    @SerialName("p_range_end") val rangeEnd: String? = null,
)

enum class DateRangePreset(val label: String) {
    HARI_INI("Hari Ini"),
    MINGGU_INI("Minggu Ini"),
    BULAN_INI("Bulan Ini"),
    SEMUA("Semua"),
}

fun DateRangePreset.toBounds(): Pair<String?, String?> {
    val zone = ZoneId.of("Asia/Jakarta")
    val now = ZonedDateTime.now(zone)
    val start: ZonedDateTime? = when (this) {
        DateRangePreset.HARI_INI -> now.toLocalDate().atStartOfDay(zone)
        DateRangePreset.MINGGU_INI -> now.toLocalDate().with(DayOfWeek.MONDAY).atStartOfDay(zone)
        DateRangePreset.BULAN_INI -> now.toLocalDate().withDayOfMonth(1).atStartOfDay(zone)
        DateRangePreset.SEMUA -> null
    }
    return start?.toInstant()?.toString() to now.toInstant().toString()
}

private val jakartaZone = ZoneId.of("Asia/Jakarta")

object SellerStatsRepository {

    suspend fun getAdStats(): SellerAdStats {
        return supabase.postgrest.rpc("seller_ad_stats").decodeList<SellerAdStats>().first()
    }

    suspend fun getPublicStats(sellerId: String): SellerPublicStats {
        return supabase.postgrest.rpc(
            "seller_public_stats",
            SellerPublicStatsParams(sellerId = sellerId)
        ).decodeList<SellerPublicStats>().first()
    }

    suspend fun getSalesTrend(preset: DateRangePreset): List<TrendPoint> = trendFor(preset, "sales")
    suspend fun getViewsTrend(preset: DateRangePreset): List<TrendPoint> = trendFor(preset, "views")
    suspend fun getVisitorsTrend(preset: DateRangePreset): List<TrendPoint> = trendFor(preset, "visitors")

    private suspend fun trendFor(preset: DateRangePreset, metric: String): List<TrendPoint> = when (preset) {
        DateRangePreset.HARI_INI -> hourlyTrend("seller_hourly_$metric")
        DateRangePreset.MINGGU_INI -> dailyTrend("seller_daily_$metric", daysSinceMonday())
        DateRangePreset.BULAN_INI -> dailyTrend("seller_daily_$metric", ZonedDateTime.now(jakartaZone).dayOfMonth)
        DateRangePreset.SEMUA -> monthlyTrend("seller_monthly_$metric")
    }

    private fun daysSinceMonday(): Int = ZonedDateTime.now(jakartaZone).dayOfWeek.value

    private suspend fun hourlyTrend(rpc: String): List<TrendPoint> {
        val byBucket = supabase.postgrest.rpc(rpc).decodeList<HourBucketRow>()
            .associate { it.hourBucket to it.count }
        return (0..5).map { TrendPoint(it.toChartHourBucketLabel(), (byBucket[it] ?: 0).toFloat()) }
    }

    private suspend fun dailyTrend(rpc: String, days: Int): List<TrendPoint> {
        val byDate = supabase.postgrest.rpc(rpc, DaysParam(days)).decodeList<DateBucketRow>()
            .associate { it.dayDate to it.count }
        return byDate.entries.sortedBy { it.key }
            .map { TrendPoint(LocalDate.parse(it.key).toChartDayLabel(), it.value.toFloat()) }
    }

    private suspend fun monthlyTrend(rpc: String, months: Int = 12): List<TrendPoint> {
        val byMonth = supabase.postgrest.rpc(rpc, MonthsParam(months)).decodeList<MonthBucketRow>()
            .associate { it.monthStart to it.count }
        return byMonth.entries.sortedBy { it.key }
            .map { TrendPoint(LocalDate.parse(it.key).toChartMonthLabel(), it.value.toFloat()) }
    }

    suspend fun getStatistikSummary(rangeStart: String?, rangeEnd: String?): SellerStatistikSummary {
        return supabase.postgrest.rpc(
            "seller_statistik_summary",
            StatistikSummaryParams(rangeStart = rangeStart, rangeEnd = rangeEnd)
        ).decodeList<SellerStatistikSummary>().first()
    }
}
