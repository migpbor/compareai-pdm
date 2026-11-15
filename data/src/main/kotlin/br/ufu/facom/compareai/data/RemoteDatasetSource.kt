package br.ufu.facom.compareai.data

import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.http.GET
import java.io.IOException
import java.util.concurrent.TimeUnit

fun interface RemoteDatasetSource {
    /** Texto do categorias.json remoto. Lança IOException ou HttpException. */
    suspend fun fetch(): String
}

internal interface DatasetApi {
    @GET("categorias.json")
    suspend fun categories(): ResponseBody
}

/** Busca o dataset por Retrofit, com uma nova tentativa em erro de rede ou 5xx. */
class RetrofitDatasetSource(
    baseUrl: String,
    client: OkHttpClient = defaultClient(),
    private val retryDelayMs: Long = 1_000,
) : RemoteDatasetSource {
    private val api = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .build()
        .create(DatasetApi::class.java)

    override suspend fun fetch(): String =
        try {
            api.categories().string()
        } catch (e: Exception) {
            if (!e.isTransient()) throw e
            delay(retryDelayMs)
            api.categories().string()
        }

    private fun Exception.isTransient() = this is IOException || (this is HttpException && code() >= 500)

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}
