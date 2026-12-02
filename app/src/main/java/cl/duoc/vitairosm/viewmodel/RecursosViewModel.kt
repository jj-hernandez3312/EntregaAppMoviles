package cl.duoc.vitairosm.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.vitairosm.data.Lectura
import cl.duoc.vitairosm.data.LecturasRepository
import cl.duoc.vitairosm.data.TemaLectura
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LecturasUiState(
    val tema: TemaLectura = TemaLectura.HABITOS,
    val resultados: List<Lectura> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,
    val consultado: Boolean = false
)

class RecursosViewModel(private val repo: LecturasRepository = LecturasRepository()) : ViewModel() {
    private val _lecturas = MutableStateFlow(LecturasUiState())
    val lecturas = _lecturas.asStateFlow()
    private var consulta: Job? = null

    fun iniciar() {
        if (!_lecturas.value.consultado && !_lecturas.value.cargando) seleccionar(_lecturas.value.tema)
    }

    fun seleccionar(tema: TemaLectura) {
        consulta?.cancel()
        _lecturas.value = LecturasUiState(tema = tema, cargando = true)
        consulta = viewModelScope.launch {
            try {
                _lecturas.value = LecturasUiState(tema, repo.buscar(tema), consultado = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _lecturas.value = LecturasUiState(
                    tema = tema,
                    error = "No se pudieron cargar las lecturas de Open Library.",
                    consultado = true
                )
            }
        }
    }

    fun reintentar() = seleccionar(_lecturas.value.tema)
}
