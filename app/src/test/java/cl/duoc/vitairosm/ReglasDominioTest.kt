package cl.duoc.vitairosm

import cl.duoc.vitairosm.domain.Disponibilidad
import cl.duoc.vitairosm.domain.MotorOrientacion
import cl.duoc.vitairosm.model.AccionSugerida
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.EstadoCita
import cl.duoc.vitairosm.util.Formato
import cl.duoc.vitairosm.validacion.Validadores
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReglasDominioTest {
    @Test
    fun detectaLimitesDeCampos() {
        assertNotNull(Validadores.nombre(" "))
        assertNotNull(Validadores.nombre("a".repeat(41)))
        assertNotNull(Validadores.nombre("Ana3"))
        assertNotNull(Validadores.correo(""))
        assertNotNull(Validadores.edad(""))
        assertNotNull(Validadores.edad("años"))
        assertNotNull(Validadores.edad("100"))
        assertNotNull(Validadores.clave(""))
        assertNotNull(Validadores.clave("12345678"))
        assertNotNull(Validadores.clave("letraslargas"))
        assertNotNull(Validadores.confirmarClave("clave", ""))
        assertNotNull(Validadores.nota(" "))
        assertNotNull(Validadores.nota("a".repeat(301)))
        assertNotNull(Validadores.motivo(" "))
        assertNotNull(Validadores.motivo("1234"))
        assertNotNull(Validadores.motivo("a".repeat(121)))
        assertNotNull(Validadores.mensaje("a".repeat(201)))
        assertNotNull(Validadores.hora(" "))
        assertNotNull(Validadores.animo(6))
        assertNull(Validadores.animo(5))
    }

    @Test
    fun clasificaLasRespuestasDeOrientacion() {
        val ejemplos = mapOf(
            "Tengo ANSIEDAD" to AccionSugerida.RECURSOS,
            "Tengo insomnio" to AccionSugerida.REGISTRO,
            "Esta tarea me tiene estresado" to AccionSugerida.REGISTRO,
            "¿Hay alguna técnica?" to AccionSugerida.RECURSOS,
            "¿Qué puedes hacer?" to AccionSugerida.NINGUNA,
            "Gracias" to AccionSugerida.NINGUNA,
            "Hoy fue un día normal" to AccionSugerida.REGISTRO
        )
        ejemplos.forEach { (mensaje, accion) ->
            assertEquals(mensaje, accion, MotorOrientacion.responder(mensaje).accion)
        }
        assertEquals(AccionSugerida.NINGUNA, MotorOrientacion.bienvenida().accion)
    }

    @Test
    fun disponibilidadDistingueReservasCanceladasYAlEditarNoBloqueaLaMismaCita() {
        val dia = "2026-12-08"
        val ahora = LocalDateTime.parse("2026-12-07T08:00")
        val cita = Cita("a", 1, dia, "09:00", "Prueba", EstadoCita.CONFIRMADA, 1L, false)
        assertFalse(Disponibilidad.slots(1, dia, listOf(cita), ahora).first().disponible)
        assertTrue(Disponibilidad.slots(1, dia, listOf(cita.copy(estado = EstadoCita.CANCELADA)), ahora).first().disponible)
        assertTrue(Disponibilidad.slots(1, dia, emptyList(), ahora.plusDays(3), cita).first().disponible)
        assertTrue(Disponibilidad.slots(1, "2026-12-06", emptyList(), ahora.minusDays(3)).none { it.disponible })
        assertTrue(Disponibilidad.slots(99, dia, emptyList(), ahora).isEmpty())
        assertEquals("AABBCC", Formato.codigoCorto("123-aabbcc"))
        assertTrue(Formato.fechaCorta(dia).contains("8"))
        assertTrue(Formato.fechaHora(1L).isNotBlank())
        assertTrue(Formato.hoyLegible().first().isUpperCase())
        assertTrue(Formato.inicialDia(LocalDate.parse(dia)).isNotBlank())
    }
}
