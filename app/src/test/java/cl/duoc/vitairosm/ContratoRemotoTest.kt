package cl.duoc.vitairosm

import cl.duoc.vitairosm.data.remote.AgendaApi
import cl.duoc.vitairosm.data.remote.BitacoraApi
import cl.duoc.vitairosm.data.remote.Importacion
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.EstadoCita
import cl.duoc.vitairosm.model.RegistroEmocional
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID

class ContratoRemotoTest {
    @Test
    fun bitacoraUsaElContratoSpringBoot() = runBlocking {
        val api = cliente("VITAIROS_TEST_BITACORA_URL").create(BitacoraApi::class.java)
        val instalacion = UUID.randomUUID().toString()
        val registro = RegistroEmocional(UUID.randomUUID().toString(), 4, "Sueño", "Nota ficticia", 1000L)
        try {
            assertEquals(registro, api.crear(instalacion, registro))
            val edicion = registro.copy(nota = "Nota ficticia editada")
            assertEquals(edicion, api.editar(instalacion, registro.id, edicion))
            api.importar(instalacion, Importacion(listOf(registro)))
            assertEquals(listOf(edicion), api.listar(instalacion))
            api.eliminar(instalacion, registro.id)
            assertEquals(emptyList<RegistroEmocional>(), api.listar(instalacion))
        } finally {
            api.limpiar(instalacion)
        }
    }

    @Test
    fun agendaUsaElContratoSpringBoot() = runBlocking {
        val api = cliente("VITAIROS_TEST_AGENDA_URL").create(AgendaApi::class.java)
        val instalacion = UUID.randomUUID().toString()
        val fecha = LocalDate.now(ZoneId.of("America/Santiago")).with(TemporalAdjusters.next(DayOfWeek.MONDAY))
        val cita = Cita(UUID.randomUUID().toString(), 1, fecha.toString(), "09:00", "Motivo ficticio",
            EstadoCita.PENDIENTE, 1000L, false)
        try {
            assertEquals(EstadoCita.CONFIRMADA, api.crear(instalacion, cita).estado)
            assertEquals("10:30", api.editar(instalacion, cita.id, cita.copy(hora = "10:30")).hora)
            assertEquals(EstadoCita.CANCELADA, api.cancelar(instalacion, cita.id).estado)
            assertEquals(1, api.listar(instalacion).size)
            api.eliminar(instalacion, cita.id)
            assertFalse(api.listar(instalacion).any { it.id == cita.id })
        } finally {
            api.limpiar(instalacion)
        }
    }

    private fun cliente(variable: String): Retrofit {
        val url = System.getenv(variable)
        assumeTrue("Inicia Spring Boot y configura $variable para esta prueba.", !url.isNullOrBlank())
        return Retrofit.Builder().baseUrl(checkNotNull(url))
            .addConverterFactory(GsonConverterFactory.create()).build()
    }
}
