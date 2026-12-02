package cl.duoc.vitairosm.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.vitairosm.data.VitairosRepository
import cl.duoc.vitairosm.model.Campo
import cl.duoc.vitairosm.model.PreferenciasApp
import cl.duoc.vitairosm.model.Usuario
import cl.duoc.vitairosm.validacion.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class SesionUiState(
    val cargado: Boolean = false,
    val prefs: PreferenciasApp = PreferenciasApp(),
    val usuario: Usuario? = null,
    val avisoAceptado: Boolean = false,
    val errorAviso: String? = null,
    val hora: Campo = Campo(PreferenciasApp().horaRecordatorio, valido = true),
    val hayDatosLocales: Boolean = false,
    val operandoDatos: Boolean = false,
    val mensaje: String? = null
)

class SesionViewModel(private val repo: VitairosRepository) : ViewModel() {
    private val _estado = MutableStateFlow(SesionUiState())
    val estado: StateFlow<SesionUiState> = _estado.asStateFlow()
    private var horaCargada = false

    init {
        viewModelScope.launch {
            combine(repo.preferencias, repo.usuario, repo.hayDatosLocales, ::Triple).collect { (p, u, locales) ->
                _estado.update {
                    it.copy(
                        cargado = true,
                        prefs = p,
                        usuario = u,
                        hayDatosLocales = locales,
                        hora = if (horaCargada) it.hora else Campo(p.horaRecordatorio, valido = true)
                    )
                }
                horaCargada = true
            }
        }
    }

    fun onAvisoChange(valor: Boolean) {
        _estado.update { it.copy(avisoAceptado = valor, errorAviso = null) }
    }

    fun confirmarAviso(onOk: () -> Unit) {
        if (!_estado.value.avisoAceptado) {
            _estado.update { it.copy(errorAviso = Validadores.terminos(false)) }
            return
        }
        viewModelScope.launch {
            repo.aceptarOnboarding()
            onOk()
        }
    }

    fun cerrarSesion(onOk: () -> Unit) {
        viewModelScope.launch {
            repo.cerrarSesion()
            onOk()
        }
    }

    fun onModoOscuro(activado: Boolean) {
        viewModelScope.launch { repo.guardarModoOscuro(activado) }
    }

    fun onRecordatorios(activado: Boolean) {
        viewModelScope.launch { repo.guardarRecordatorios(activado) }
    }

    fun onPermisoDenegado() {
        viewModelScope.launch { repo.guardarRecordatorios(false) }
        mostrarMensaje("Sin permiso de notificaciones no se pueden enviar recordatorios")
    }

    fun onHoraChange(valor: String) {
        _estado.update { it.copy(hora = it.hora.escribir(valor.take(5), Validadores::hora)) }
    }

    fun onHoraBlur() {
        _estado.update { it.copy(hora = it.hora.revisar(Validadores::hora)) }
    }

    fun guardarHora() {
        val hora = _estado.value.hora.revisar(Validadores::hora)
        _estado.update { it.copy(hora = hora) }
        if (hora.error != null) return
        viewModelScope.launch {
            repo.guardarHora(hora.valor)
            mostrarMensaje("Hora de recordatorio guardada: ${hora.valor}")
        }
    }

    fun cargarDatosPrueba() {
        operarDatos("Datos sintéticos cargados", repo::cargarDatosPrueba)
    }

    fun importarDatosLocales() {
        operarDatos("Registros y citas locales importados", repo::importarDatosLocales)
    }

    fun borrarDatos() {
        operarDatos("Registros, citas y conversación eliminados", repo::borrarDatos)
    }

    private fun operarDatos(exito: String, operacion: suspend () -> String?) {
        if (_estado.value.operandoDatos) return
        _estado.update { it.copy(operandoDatos = true) }
        viewModelScope.launch {
            try {
                mostrarMensaje(operacion() ?: exito)
            } catch (_: IOException) {
                mostrarMensaje("No se pudo acceder a los datos locales.")
            } finally {
                _estado.update { it.copy(operandoDatos = false) }
            }
        }
    }

    fun mostrarMensaje(texto: String) {
        _estado.update { it.copy(mensaje = texto) }
    }

    fun limpiarMensaje() {
        _estado.update { it.copy(mensaje = null) }
    }
}
