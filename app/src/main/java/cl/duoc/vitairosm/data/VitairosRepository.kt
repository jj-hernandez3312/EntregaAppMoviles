package cl.duoc.vitairosm.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.duoc.vitairosm.data.remote.AgendaApi
import cl.duoc.vitairosm.data.remote.BitacoraApi
import cl.duoc.vitairosm.data.remote.ColeccionRemota
import cl.duoc.vitairosm.data.remote.Importacion
import cl.duoc.vitairosm.data.remote.VitairosApi
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.MensajeChat
import cl.duoc.vitairosm.model.PreferenciasApp
import cl.duoc.vitairosm.model.RegistroEmocional
import cl.duoc.vitairosm.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vitairos_prefs")

class VitairosRepository internal constructor(
    private val ds: DataStore<Preferences>,
    private val apiBitacora: Lazy<BitacoraApi>,
    private val apiAgenda: Lazy<AgendaApi>
) {
    constructor(context: Context) : this(
        context.applicationContext.dataStore,
        lazy { VitairosApi.bitacora },
        lazy { VitairosApi.agenda }
    )

    private val bitacora = ColeccionRemota<RegistroEmocional>("Bitácora")
    private val agenda = ColeccionRemota<Cita>("Agenda")

    private object K {
        val ONBOARDING = booleanPreferencesKey("onboarding")
        val SESION = booleanPreferencesKey("sesion")
        val OSCURO = booleanPreferencesKey("modo_oscuro")
        val RECORDATORIOS = booleanPreferencesKey("recordatorios")
        val HORA = stringPreferencesKey("hora_recordatorio")
        val USUARIO = stringPreferencesKey("usuario")
        val REGISTROS = stringPreferencesKey("registros")
        val CITAS = stringPreferencesKey("citas")
        val CHAT = stringPreferencesKey("chat")
        val INSTALACION = stringPreferencesKey("instalacion_remota")
    }

    private val datos: Flow<Preferences> = ds.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val preferencias: Flow<PreferenciasApp> = datos.map { p ->
        PreferenciasApp(
            onboardingAceptado = p[K.ONBOARDING] ?: false,
            sesionActiva = p[K.SESION] ?: false,
            modoOscuro = p[K.OSCURO] ?: false,
            recordatorios = p[K.RECORDATORIOS] ?: false,
            horaRecordatorio = p[K.HORA] ?: "20:00"
        )
    }

    val usuario: Flow<Usuario?> = datos.map { leerUsuario(it[K.USUARIO]) }

    val estadoBitacora = bitacora.estado
    val estadoAgenda = agenda.estado

    val registros = estadoBitacora.map { it.datos }
    val citas = estadoAgenda.map { it.datos }

    val chat: Flow<List<MensajeChat>> = datos.map { leerChat(it[K.CHAT]) }

    suspend fun aceptarOnboarding() {
        ds.edit { it[K.ONBOARDING] = true }
    }

    suspend fun registrarUsuario(usuario: Usuario) {
        ds.edit {
            it[K.USUARIO] = usuarioAJson(usuario)
            it[K.SESION] = true
        }
    }

    suspend fun iniciarSesion() {
        ds.edit { it[K.SESION] = true }
    }

    suspend fun cerrarSesion() {
        ds.edit { it[K.SESION] = false }
    }

    suspend fun guardarModoOscuro(activado: Boolean) {
        ds.edit { it[K.OSCURO] = activado }
    }

    suspend fun guardarRecordatorios(activado: Boolean) {
        ds.edit { it[K.RECORDATORIOS] = activado }
    }

    suspend fun guardarHora(hora: String) {
        ds.edit { it[K.HORA] = hora }
    }

    private suspend fun instalacion(): String {
        ds.data.first()[K.INSTALACION]?.let { return it }
        val preferencias = ds.edit {
            if (it[K.INSTALACION] == null) it[K.INSTALACION] = UUID.randomUUID().toString()
        }
        return checkNotNull(preferencias[K.INSTALACION])
    }

    suspend fun recargarBitacora() = bitacora.ejecutar {
        apiBitacora.value.listar(instalacion())
    }

    suspend fun recargarAgenda() = agenda.ejecutar {
        apiAgenda.value.listar(instalacion())
    }

    suspend fun guardarRegistro(registro: RegistroEmocional, editar: Boolean) = bitacora.ejecutar { lista ->
        val instalacion = instalacion()
        val api = apiBitacora.value
        val guardado = if (editar) api.editar(instalacion, registro.id, registro) else api.crear(instalacion, registro)
        (lista.filterNot { it.id == guardado.id } + guardado).sortedByDescending { it.fechaMillis }
    }

    suspend fun eliminarRegistro(id: String) = bitacora.ejecutar { lista ->
        eliminarSiExiste { apiBitacora.value.eliminar(instalacion(), id) }
        lista.filterNot { it.id == id }
    }

    suspend fun guardarCita(cita: Cita, editar: Boolean) = agenda.ejecutar { lista ->
        val instalacion = instalacion()
        val api = apiAgenda.value
        val guardada = if (editar) api.editar(instalacion, cita.id, cita) else api.crear(instalacion, cita)
        (lista.filterNot { it.id == guardada.id } + guardada).sortedWith(compareBy({ it.fecha }, { it.hora }))
    }

    suspend fun cancelarCita(id: String) = agenda.ejecutar { lista ->
        val cancelada = apiAgenda.value.cancelar(instalacion(), id)
        lista.map { if (it.id == id) cancelada else it }
    }

    suspend fun eliminarCita(id: String) = agenda.ejecutar { lista ->
        eliminarSiExiste { apiAgenda.value.eliminar(instalacion(), id) }
        lista.filterNot { it.id == id }
    }

    private suspend fun eliminarSiExiste(eliminar: suspend () -> Unit) {
        try {
            eliminar()
        } catch (e: HttpException) {
            if (e.code() != 404) throw e
        }
    }

    suspend fun agregarMensaje(mensaje: MensajeChat) {
        ds.edit { p -> p[K.CHAT] = chatAJson((leerChat(p[K.CHAT]) + mensaje).takeLast(100)) }
    }

    suspend fun reiniciarChat() {
        ds.edit { it.remove(K.CHAT) }
    }

    suspend fun cargarDatosPrueba(): String? = importar(DatosPrueba.registros(), DatosPrueba.citas())

    val hayDatosLocales = datos.map { !it[K.REGISTROS].isNullOrBlank() || !it[K.CITAS].isNullOrBlank() }

    suspend fun importarDatosLocales(): String? {
        val preferencias = ds.data.first()
        val registros = leerRegistros(preferencias[K.REGISTROS])
        val citas = leerCitas(preferencias[K.CITAS])
        val error = importar(registros, citas)
        if (error == null) {
            ds.edit { it.remove(K.REGISTROS); it.remove(K.CITAS) }
        }
        return error
    }

    private suspend fun importar(registros: List<RegistroEmocional>, citas: List<Cita>): String? = coroutineScope {
        val resultadoBitacora = async {
            if (registros.isEmpty()) return@async null
            bitacora.ejecutar {
                val id = instalacion()
                registros.chunked(100).forEach { apiBitacora.value.importar(id, Importacion(it)) }
                apiBitacora.value.listar(id)
            }
        }
        val resultadoAgenda = async {
            if (citas.isEmpty()) return@async null
            agenda.ejecutar {
                val id = instalacion()
                citas.chunked(100).forEach { apiAgenda.value.importar(id, Importacion(it)) }
                apiAgenda.value.listar(id)
            }
        }
        listOfNotNull(resultadoBitacora.await(), resultadoAgenda.await()).takeIf { it.isNotEmpty() }
            ?.joinToString(" ")
    }

    suspend fun borrarDatos(): String? {
        val error = coroutineScope {
            val errorBitacora = async { bitacora.ejecutar { apiBitacora.value.limpiar(instalacion()); emptyList() } }
            val errorAgenda = async { agenda.ejecutar { apiAgenda.value.limpiar(instalacion()); emptyList() } }
            listOfNotNull(errorBitacora.await(), errorAgenda.await()).takeIf { it.isNotEmpty() }?.joinToString(" ")
        }
        if (error == null) ds.edit { it.remove(K.REGISTROS); it.remove(K.CITAS); it.remove(K.CHAT) }
        return error
    }
}
