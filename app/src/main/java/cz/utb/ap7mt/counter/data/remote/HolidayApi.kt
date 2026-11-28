package cz.utb.ap7mt.counter.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface HolidayApi {
    @Headers("User-Agent: AP7MT-Counter/1.0 (Android; educational project)")
    @GET("PublicHolidays")
    suspend fun holidays(
        @Query("validFrom") from: String,
        @Query("validTo") to: String,
        @Query("countryIsoCode") country: String = "CZ",
        @Query("languageIsoCode") language: String = "CS",
    ): List<HolidayDto>
}

fun createHolidayApi(): HolidayApi = Retrofit.Builder()
    .baseUrl("https://openholidaysapi.org/")
    .client(OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build())
    .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
    .build().create(HolidayApi::class.java)
