package cl.duoc.vitairosm.data.remote

import cl.duoc.vitairosm.BuildConfig
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.RegistroEmocional
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

internal data class Importacion<T>(@SerializedName("elementos") val elementos: List<T>)

internal interface BitacoraApi {
    @GET("api/registros")
    suspend fun listar(@Header("X-Instalacion") instalacion: String): List<RegistroEmocional>

    @POST("api/registros")
    suspend fun crear(@Header("X-Instalacion") instalacion: String, @Body registro: RegistroEmocional): RegistroEmocional

    @PUT("api/registros/{id}")
    suspend fun editar(@Header("X-Instalacion") instalacion: String, @Path("id") id: String, @Body registro: RegistroEmocional): RegistroEmocional

    @DELETE("api/registros/{id}")
    suspend fun eliminar(@Header("X-Instalacion") instalacion: String, @Path("id") id: String)

    @DELETE("api/registros")
    suspend fun limpiar(@Header("X-Instalacion") instalacion: String)

    @POST("api/registros/importacion")
    suspend fun importar(@Header("X-Instalacion") instalacion: String, @Body lote: Importacion<RegistroEmocional>)
}

internal interface AgendaApi {
    @GET("api/citas")
    suspend fun listar(@Header("X-Instalacion") instalacion: String): List<Cita>

    @POST("api/citas")
    suspend fun crear(@Header("X-Instalacion") instalacion: String, @Body cita: Cita): Cita

    @PUT("api/citas/{id}")
    suspend fun editar(@Header("X-Instalacion") instalacion: String, @Path("id") id: String, @Body cita: Cita): Cita

    @PATCH("api/citas/{id}/cancelacion")
    suspend fun cancelar(@Header("X-Instalacion") instalacion: String, @Path("id") id: String): Cita

    @DELETE("api/citas/{id}")
    suspend fun eliminar(@Header("X-Instalacion") instalacion: String, @Path("id") id: String)

    @DELETE("api/citas")
    suspend fun limpiar(@Header("X-Instalacion") instalacion: String)

    @POST("api/citas/importacion")
    suspend fun importar(@Header("X-Instalacion") instalacion: String, @Body lote: Importacion<Cita>)
}

internal object VitairosApi {
    private val cliente = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    val bitacora: BitacoraApi by lazy { crear(BuildConfig.BITACORA_URL, BitacoraApi::class.java) }
    val agenda: AgendaApi by lazy { crear(BuildConfig.AGENDA_URL, AgendaApi::class.java) }
    val openLibrary: OpenLibraryApi by lazy { crear("https://openlibrary.org/", OpenLibraryApi::class.java) }

    private fun <T> crear(url: String, servicio: Class<T>): T = Retrofit.Builder()
        .baseUrl(url)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(servicio)
}
