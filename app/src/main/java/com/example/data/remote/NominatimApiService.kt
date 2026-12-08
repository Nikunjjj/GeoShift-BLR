package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class NominatimAddress(
    @param:Json(name = "road") val road: String? = null,
    @param:Json(name = "neighbourhood") val neighbourhood: String? = null,
    @param:Json(name = "suburb") val suburb: String? = null,
    @param:Json(name = "city_district") val cityDistrict: String? = null,
    @param:Json(name = "city") val city: String? = null,
    @param:Json(name = "town") val town: String? = null,
    @param:Json(name = "state") val state: String? = null,
    @param:Json(name = "postcode") val postcode: String? = null,
)

@JsonClass(generateAdapter = true)
data class NominatimPlaceDto(
    @param:Json(name = "place_id") val placeId: Long = 0,
    @param:Json(name = "lat") val lat: String = "0.0",
    @param:Json(name = "lon") val lon: String = "0.0",
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "display_name") val displayName: String? = null,
    @param:Json(name = "address") val address: NominatimAddress? = null,
)

interface NominatimApiService {
    @GET("search")
    suspend fun searchPlaces(
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("limit") limit: Int = 6,
        @Query("countrycodes") countryCodes: String = "in",
        // Viewbox covering Greater Bengaluru (west, north, east, south)
        @Query("viewbox") viewbox: String = "77.35,13.28,77.90,12.72",
        @Query("bounded") bounded: Int = 0,
    ): List<NominatimPlaceDto>

    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("format") format: String = "jsonv2",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("zoom") zoom: Int = 18,
    ): NominatimPlaceDto

    companion object {
        private const val BASE_URL = "https://nominatim.openstreetmap.org/"

        fun create(): NominatimApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "GeoShiftBLR/1.0 (Android Bengaluru Showcase)")
                        .header("Accept-Language", "en")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(NominatimApiService::class.java)
        }
    }
}
