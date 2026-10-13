package com.barkosku.app.data

import com.barkosku.app.model.Region
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class RegionAncestryRow(
    val name: String,
    @SerialName("parent_id") val parentId: String? = null,
)

object RegionRepository {

    suspend fun getRegions(parentId: String?): List<Region> {
        return supabase.from("regions").select {
            filter {
                if (parentId != null) {
                    eq("parent_id", parentId)
                } else {
                    eq("level", "provinsi")
                }
            }
            order("name", Order.ASCENDING)
        }.decodeList<Region>()
    }

    suspend fun getCityName(kelurahanDesaId: String): String? =
        walkUpAncestry(kelurahanDesaId, levelsUp = 2)?.name?.toDisplayCase()

    suspend fun getProvinceName(kelurahanDesaId: String): String? =
        walkUpAncestry(kelurahanDesaId, levelsUp = 3)?.name?.toProvinceDisplayCase()

    private suspend fun walkUpAncestry(regionId: String, levelsUp: Int): RegionAncestryRow? {
        var current = fetchAncestryRow(regionId) ?: return null
        repeat(levelsUp) {
            val parentId = current.parentId ?: return null
            current = fetchAncestryRow(parentId) ?: return null
        }
        return current
    }

    private suspend fun fetchAncestryRow(regionId: String): RegionAncestryRow? {
        return supabase.from("regions").select(Columns.raw("name, parent_id")) {
            filter { eq("id", regionId) }
        }.decodeSingleOrNull<RegionAncestryRow>()
    }

    suspend fun findByName(parentId: String?, name: String): Region? {
        val candidates = getRegions(parentId)
        if (candidates.isEmpty()) return null

        val normalizedQuery = normalizeRegionName(name)
        val query = if (parentId == null) {
            PROVINCE_NAME_ALIASES[normalizedQuery] ?: normalizedQuery
        } else {
            normalizedQuery
        }

        return candidates.firstOrNull { normalizeRegionName(it.name) == query }
            ?: candidates.firstOrNull { candidate ->
                val normalizedCandidate = normalizeRegionName(candidate.name)
                normalizedCandidate.contains(query) || query.contains(normalizedCandidate)
            }
    }
}

fun String.toDisplayCase(): String =
    lowercase().split(" ").joinToString(" ") { word -> word.replaceFirstChar(Char::titlecase) }

private val PROVINCE_ABBREVIATION_WORDS = setOf("DI", "DKI")

fun String.toProvinceDisplayCase(): String =
    trim().split(" ").joinToString(" ") { word ->
        if (word.uppercase() in PROVINCE_ABBREVIATION_WORDS) {
            word.uppercase()
        } else {
            word.lowercase().replaceFirstChar(Char::titlecase)
        }
    }

private val ADMIN_NAME_PREFIXES = listOf("KABUPATEN", "KOTA", "KECAMATAN", "KELURAHAN", "DESA", "PROVINSI")

private val PROVINCE_NAME_ALIASES = mapOf(
    "DAERAH ISTIMEWA YOGYAKARTA" to "DI YOGYAKARTA",
    "DAERAH KHUSUS IBUKOTA JAKARTA" to "DKI JAKARTA",
)

private fun normalizeRegionName(name: String): String {
    val upper = name.trim().uppercase()
    val prefix = ADMIN_NAME_PREFIXES.firstOrNull { upper.startsWith("$it ") }
    return if (prefix != null) upper.removePrefix(prefix).trim() else upper
}
