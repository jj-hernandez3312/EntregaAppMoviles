package cl.duoc.vitairosm.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

internal interface OpenLibraryApi {
    @Headers("User-Agent: VITAIROS-M/1.1")
    @GET("search.json?fields=key,title,author_name&lang=es&limit=8")
    suspend fun buscar(@Query("q") consulta: String): RespuestaOpenLibrary
}

internal data class RespuestaOpenLibrary(
    @SerializedName("docs") val resultados: List<LibroOpenLibrary>?
)

internal data class LibroOpenLibrary(
    @SerializedName("key") val clave: String?,
    @SerializedName("title") val titulo: String?,
    @SerializedName("author_name") val autores: List<String?>?
)
