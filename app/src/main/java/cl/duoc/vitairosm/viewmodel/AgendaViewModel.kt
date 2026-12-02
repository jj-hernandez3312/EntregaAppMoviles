package cl.duoc.vitairosm.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.vitairosm.data.VitairosRepository
import cl.duoc.vitairosm.domain.Disponibilidad
import cl.duoc.vitairosm.model.Campo
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.EstadoCita
import cl.duoc.vitairosm.model.Slot
import cl.duoc.vitairosm.validacion.Validadores
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AgendarFormUiState(
    val id: String = UUID.randomUUID().toString(),
    val original: Cita? = null,
    val profesionalId: Int? = null,
    val errorProfesional: String? = null,
    val fecha: String? = null,
    val errorFecha: String? = null,
    val hora: String? = null,
    val errorHora: String? = null,
    val motivo: Campo = Campo(),
    val recordatorio: Boolean = false,
    val avisoPermiso: String? = null,
    val guardando: Boolean = false,
    val errorServidor: String? = null
)

data class AgendaUiState(
    val form: AgendarFormUiState = AgendarFormUiState(),
    val citas: List<Cita> = emptyList(),
    val slots: List<Slot> = emptyList(),
    val fechas: List<String> = emptyList(),
    val cargando: Boolean = false,
    val errorServidor: String? = null
)

class AgendaViewModel(
    private val repo: VitairosRepository,
    private val notificarConfirmacion: (Cita) -> Unit
) : ViewModel() {

    private val _form = MutableStateFlow(AgendarFormUiState())

    private val _mensajes = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensajes: SharedFlow<String> = _mensajes.asSharedFlow()

    val estado: StateFlow<AgendaUiState> =
        combine(_form, repo.estadoAgenda) { form, remoto ->
            val citas = remoto.datos
            val otras = citas.filterNot { it.id == form.original?.id }
            AgendaUiState(
                form = form,
                citas = citas,
                slots = Disponibilidad.slots(form.profesionalId, form.fecha, otras, citaEditada = form.original),
                fechas = (Disponibilidad.fechas() + listOfNotNull(form.original?.fecha)).distinct().sorted(),
                cargando = remoto.cargando,
                errorServidor = remoto.error
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AgendaUiState())

    fun recargar() {
        viewModelScope.launch { repo.recargarAgenda() }
    }

    fun onProfesional(id: Int) {
        _form.update { it.copy(profesionalId = id, errorProfesional = null, hora = null, errorHora = null) }
    }

    fun onFecha(fecha: String) {
        _form.update { it.copy(fecha = fecha, errorFecha = null, hora = null, errorHora = null) }
    }

    fun onHora(hora: String) {
        _form.update { it.copy(hora = hora, errorHora = null) }
    }

    fun onMotivoChange(valor: String) {
        _form.update { it.copy(motivo = it.motivo.escribir(valor, Validadores::motivo)) }
    }

    fun onMotivoBlur() {
        _form.update { it.copy(motivo = it.motivo.revisar(Validadores::motivo)) }
    }

    fun onRecordatorio(activado: Boolean) {
        _form.update { it.copy(recordatorio = activado, avisoPermiso = null) }
    }

    fun onPermisoDenegado() {
        _form.update {
            it.copy(recordatorio = false, avisoPermiso = "Sin permiso de notificaciones no se enviará el recordatorio")
        }
    }

    fun confirmarCita(onCreada: () -> Unit) {
        val s = _form.value
        if (s.guardando) return
        val citas = estado.value.citas.filterNot { it.id == s.original?.id }
        val motivo = s.motivo.revisar(Validadores::motivo)
        val errorProfesional = Validadores.seleccion(s.profesionalId?.toString(), "Elige un profesional")
        val errorFecha = Validadores.seleccion(s.fecha, "Elige una fecha")
        var errorHora = Validadores.seleccion(s.hora, "Elige un horario")

        if (errorHora == null && s.profesionalId != null) {
            val disponible = Disponibilidad.slots(s.profesionalId, s.fecha, citas, citaEditada = s.original)
                .firstOrNull { it.hora == s.hora }?.disponible == true
            val choque = citas.any { it.estado != EstadoCita.CANCELADA && it.fecha == s.fecha && it.hora == s.hora }
            errorHora = when {
                !disponible -> "Ese horario ya no está disponible"
                choque -> "Ya tienes una cita en ese horario"
                else -> null
            }
        }

        _form.update {
            it.copy(motivo = motivo, errorProfesional = errorProfesional, errorFecha = errorFecha, errorHora = errorHora)
        }
        if (listOf(motivo.error, errorProfesional, errorFecha, errorHora).any { it != null }) return

        val profesionalId = s.profesionalId ?: return
        val fecha = s.fecha ?: return
        val hora = s.hora ?: return
        _form.update { it.copy(guardando = true, errorServidor = null) }
        viewModelScope.launch {
            val cita = Cita(
                id = s.id,
                profesionalId = profesionalId,
                fecha = fecha,
                hora = hora,
                motivo = motivo.valor.trim(),
                estado = s.original?.estado ?: EstadoCita.CONFIRMADA,
                creadaMillis = s.original?.creadaMillis ?: System.currentTimeMillis(),
                recordatorio = s.recordatorio
            )
            val error = repo.guardarCita(cita, editar = s.original != null)
            if (error != null) {
                _form.update { it.copy(guardando = false, errorServidor = error) }
                return@launch
            }
            _form.value = AgendarFormUiState()
            if (s.original == null && cita.recordatorio) notificarConfirmacion(cita)
            onCreada()
        }
    }

    fun cancelar(id: String) {
        viewModelScope.launch {
            if (repo.cancelarCita(id) == null) _mensajes.tryEmit("Cita cancelada")
        }
    }

    fun eliminar(id: String) {
        viewModelScope.launch {
            if (repo.eliminarCita(id) == null) _mensajes.tryEmit("Cita eliminada")
        }
    }

    fun editar(cita: Cita) {
        _form.value = AgendarFormUiState(
            id = cita.id,
            original = cita,
            profesionalId = cita.profesionalId,
            fecha = cita.fecha,
            hora = cita.hora,
            motivo = Campo(cita.motivo, valido = true),
            recordatorio = cita.recordatorio
        )
    }

    fun limpiarFormulario() {
        _form.value = AgendarFormUiState()
    }
}
