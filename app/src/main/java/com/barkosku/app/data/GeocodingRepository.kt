package com.barkosku.app.data

import com.barkosku.app.BuildConfig
import com.barkosku.app.model.Region
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val geocodingHttpClient = HttpClient(OkHttp)
private val geocodingJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class GeocodeResponse(
    val results: List<GeocodeResult> = emptyList(),
)

@Serializable
private data class GeocodeResult(
    @SerialName("formatted_address") val formattedAddress: String = "",
    @SerialName("address_components") val addressComponents: List<AddressComponent> = emptyList(),
)

@Serializable
private data class AddressComponent(
    @SerialName("long_name") val longName: String,
    val types: List<String> = emptyList(),
)

data class ResolvedLocation(
    val formattedAddress: String,
    val provinsi: Region?,
    val kabupatenKota: Region?,
    val kecamatan: Region?,
    val kelurahanDesa: Region?,
)

object GeocodingRepository {

    suspend fun reverseGeocode(lat: Double, lng: Double): ResolvedLocation? {
        val response = geocodingHttpClient.get(
            "https://maps.googleapis.com/maps/api/geocode/json?latlng=$lat,$lng&key=${BuildConfig.MAPS_API_KEY}&language=id"
        )
        val result = geocodingJson.decodeFromString<GeocodeResponse>(response.bodyAsText())
            .results.firstOrNull() ?: return null
        val components = result.addressComponents

        fun nameFor(vararg types: String) =
            components.firstOrNull { component -> component.types.any { it in types } }?.longName

        val provinsi = nameFor("administrative_area_level_1")
            ?.let { RegionRepository.findByName(null, it) }
        val kabupatenKota = provinsi?.let { p ->
            nameFor("administrative_area_level_2")?.let { RegionRepository.findByName(p.id, it) }
        }
        val kecamatan = kabupatenKota?.let { k ->
            nameFor("administrative_area_level_3")?.let { RegionRepository.findByName(k.id, it) }
        }
        val kelurahanDesa = kecamatan?.let { k ->
            nameFor("administrative_area_level_4", "sublocality_level_1", "sublocality")
                ?.let { RegionRepository.findByName(k.id, it) }
        }

        return ResolvedLocation(
            formattedAddress = result.formattedAddress,
            provinsi = provinsi,
            kabupatenKota = kabupatenKota,
            kecamatan = kecamatan,
            kelurahanDesa = kelurahanDesa,
        )
    }
}
