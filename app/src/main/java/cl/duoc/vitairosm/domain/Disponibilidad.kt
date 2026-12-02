package cl.duoc.vitairosm.domain

import cl.duoc.vitairosm.model.Catalogos
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.EstadoCita
import cl.duoc.vitairosm.model.Slot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Disponibilidad {
    private val zona = ZoneId.of("America/Santiago")

    fun fechas(dias: Int = 7, desde: LocalDate = LocalDate.now(zona)): List<String> =
        generateSequence(desde) { it.plusDays(1) }
            .filter { it.dayOfWeek != DayOfWeek.SUNDAY }
            .take(dias)
            .map { it.toString() }
            .toList()

    fun slots(
        profesionalId: Int?,
        fecha: String?,
        citas: List<Cita>,
        ahora: LocalDateTime = LocalDateTime.now(zona),
        citaEditada: Cita? = null
    ): List<Slot> {
        val profesional = Catalogos.profesional(profesionalId ?: -1) ?: return emptyList()
        if (fecha == null) return emptyList()
        val dia = LocalDate.parse(fecha)
        return profesional.horarios.map { hora ->
            val pasado = LocalDateTime.of(dia, LocalTime.parse(hora)).isBefore(ahora)
            val mismoHorario = citaEditada?.let {
                it.profesionalId == profesionalId && it.fecha == fecha && it.hora == hora
            } == true
            val ocupadoPorUsuario = citas.any {
                it.estado != EstadoCita.CANCELADA &&
                    it.profesionalId == profesional.id &&
                    it.fecha == fecha &&
                    it.hora == hora
            }
            Slot(hora, mismoHorario || (!pasado && dia.dayOfWeek != DayOfWeek.SUNDAY && !ocupadoPorUsuario))
        }
    }
}
