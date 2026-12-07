package mx.itson.hogarea.datos.remoto.api

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mx.itson.hogarea.datos.remoto.auth.FuenteAuth
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

val jsonApi = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

class InterceptorToken(private val auth: FuenteAuth) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { auth.token() }
        val peticion = if (token == null) {
            chain.request()
        } else {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        }
        return chain.proceed(peticion)
    }
}

object ClienteApi {
    private const val ESPERA_SEGUNDOS = 90L

    fun crear(urlBase: String, auth: FuenteAuth, depurar: Boolean): HogareaApi {
        val registro = HttpLoggingInterceptor().apply {
            level = if (depurar) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        val cliente = OkHttpClient.Builder()
            .connectTimeout(ESPERA_SEGUNDOS, TimeUnit.SECONDS)
            .readTimeout(ESPERA_SEGUNDOS, TimeUnit.SECONDS)
            .writeTimeout(ESPERA_SEGUNDOS, TimeUnit.SECONDS)
            .addInterceptor(InterceptorToken(auth))
            .addInterceptor(registro)
            .build()
        return Retrofit.Builder()
            .baseUrl(urlBase)
            .client(cliente)
            .addConverterFactory(jsonApi.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HogareaApi::class.java)
    }
}
