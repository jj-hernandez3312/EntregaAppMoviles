package cl.duoc.vitairosm.data.remote

import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

data class EstadoRemoto<T>(
    val datos: List<T> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

internal class ColeccionRemota<T>(private val nombre: String) {
    private val operaciones = Mutex()
    private val _estado = MutableStateFlow(EstadoRemoto<T>())
    val estado = _estado.asStateFlow()

    suspend fun ejecutar(actualizar: suspend (List<T>) -> List<T>): String? = operaciones.withLock {
        _estado.update { it.copy(cargando = true, error = null) }
        try {
            val datos = actualizar(_estado.value.datos)
            _estado.value = EstadoRemoto(datos)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mensaje = mensajeDeError(e, nombre)
            _estado.update { it.copy(error = mensaje) }
            mensaje
        } finally {
            _estado.update { it.copy(cargando = false) }
        }
    }

    private fun mensajeDeError(error: Exception, nombre: String): String = when (error) {
        is HttpException -> when (error.code()) {
            400 -> detalle(error) ?: "Revisa los datos ingresados."
            404 -> "El elemento ya no existe. Actualiza la lista."
            409 -> detalle(error) ?: "Hay un conflicto con los datos guardados. Actualiza e intenta de nuevo."
            else -> "El servicio de $nombre respondió con un error (${error.code()})."
        }
        is IOException -> "No hay conexión con $nombre. Comprueba el servicio e inténtalo de nuevo."
        else -> "No se pudo completar la operación en $nombre."
    }

    private fun detalle(error: HttpException): String? = try {
        Gson().fromJson(error.response()?.errorBody()?.string(), Problema::class.java)?.detail
            ?.takeUnless { it.isBlank() || it == "Invalid request content." }
    } catch (_: Exception) {
        null
    }

    private data class Problema(val detail: String?)
}
