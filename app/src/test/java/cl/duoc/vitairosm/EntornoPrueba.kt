package cl.duoc.vitairosm

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import cl.duoc.vitairosm.data.VitairosRepository
import cl.duoc.vitairosm.data.remote.AgendaApi
import cl.duoc.vitairosm.data.remote.BitacoraApi
import cl.duoc.vitairosm.data.remote.Importacion
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.EstadoCita
import cl.duoc.vitairosm.model.RegistroEmocional
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class PreferenciasMemoria(inicial: Preferences = emptyPreferences()) : DataStore<Preferences> {
    override val data = MutableStateFlow(inicial)
    private val mutex = Mutex()

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        mutex.withLock { transform(data.value).also { data.value = it } }
}

internal class BitacoraPrueba : BitacoraApi {
    val registros = linkedMapOf<String, RegistroEmocional>()
    val instalaciones = mutableSetOf<String>()
    var fallo: Exception? = null

    override suspend fun listar(instalacion: String): List<RegistroEmocional> {
        instalaciones += instalacion
        return registros.values.sortedByDescending { it.fechaMillis }
    }

    override suspend fun crear(instalacion: String, registro: RegistroEmocional): RegistroEmocional {
        fallo?.let { throw it }
        instalaciones += instalacion
        return registro.also { registros[it.id] = it }
    }

    override suspend fun editar(instalacion: String, id: String, registro: RegistroEmocional) =
        crear(instalacion, registro)

    override suspend fun eliminar(instalacion: String, id: String) {
        fallo?.let { throw it }
        registros.remove(id)
    }

    override suspend fun limpiar(instalacion: String) {
        fallo?.let { throw it }
        registros.clear()
    }

    override suspend fun importar(instalacion: String, lote: Importacion<RegistroEmocional>) {
        fallo?.let { throw it }
        for (registro in lote.elementos) registros.putIfAbsent(registro.id, registro)
    }
}

internal class AgendaPrueba : AgendaApi {
    val citas = linkedMapOf<String, Cita>()
    val instalaciones = mutableSetOf<String>()
    var fallo: Exception? = null

    override suspend fun listar(instalacion: String): List<Cita> {
        instalaciones += instalacion
        return citas.values.sortedWith(compareBy({ it.fecha }, { it.hora }))
    }

    override suspend fun crear(instalacion: String, cita: Cita): Cita {
        fallo?.let { throw it }
        instalaciones += instalacion
        return cita.copy(estado = EstadoCita.CONFIRMADA).also { citas[it.id] = it }
    }

    override suspend fun editar(instalacion: String, id: String, cita: Cita) = crear(instalacion, cita)

    override suspend fun cancelar(instalacion: String, id: String): Cita {
        fallo?.let { throw it }
        return citas.getValue(id).copy(estado = EstadoCita.CANCELADA).also { citas[id] = it }
    }

    override suspend fun eliminar(instalacion: String, id: String) {
        fallo?.let { throw it }
        citas.remove(id)
    }

    override suspend fun limpiar(instalacion: String) {
        fallo?.let { throw it }
        citas.clear()
    }

    override suspend fun importar(instalacion: String, lote: Importacion<Cita>) {
        fallo?.let { throw it }
        for (cita in lote.elementos) citas.putIfAbsent(cita.id, cita)
    }
}

internal class EntornoPrueba(val preferencias: PreferenciasMemoria = PreferenciasMemoria()) {
    val bitacora = BitacoraPrueba()
    val agenda = AgendaPrueba()
    val repo = VitairosRepository(preferencias, lazyOf(bitacora), lazyOf(agenda))
}
