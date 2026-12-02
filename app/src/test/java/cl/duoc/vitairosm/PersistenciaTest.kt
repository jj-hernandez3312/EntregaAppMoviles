package cl.duoc.vitairosm

import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import cl.duoc.vitairosm.data.citasAJson
import cl.duoc.vitairosm.data.registrosAJson
import cl.duoc.vitairosm.model.AccionSugerida
import cl.duoc.vitairosm.model.Cita
import cl.duoc.vitairosm.model.EstadoCita
import cl.duoc.vitairosm.model.MensajeChat
import cl.duoc.vitairosm.model.RegistroEmocional
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class PersistenciaTest {
    @Test
    fun conservaLaCopiaLocalSiFallaLaImportacionYReintentaSinDuplicar() = runTest {
        val registro = RegistroEmocional("local", 3, "Sueño", "Registro de prueba", 1000L)
        val cita = Cita("local", 1, "2025-08-01", "09:00", "Cita de prueba", EstadoCita.CANCELADA, 1000L, true)
        val preferencias = PreferenciasMemoria(preferencesOf(
            stringPreferencesKey("registros") to registrosAJson(listOf(registro)),
            stringPreferencesKey("citas") to citasAJson(listOf(cita))
        ))
        val entorno = EntornoPrueba(preferencias)
        val repo = entorno.repo
        assertTrue(repo.hayDatosLocales.first())

        entorno.agenda.fallo = IOException("sin servidor")
        assertTrue(repo.importarDatosLocales().orEmpty().contains("Agenda"))
        assertTrue(repo.hayDatosLocales.first())
        assertEquals(registro, entorno.bitacora.registros.values.single())
        assertTrue(entorno.agenda.citas.isEmpty())

        entorno.agenda.fallo = null
        assertNull(repo.importarDatosLocales())
        assertFalse(repo.hayDatosLocales.first())
        assertEquals(listOf(registro), repo.registros.first())
        assertEquals(listOf(cita), repo.citas.first())
        assertEquals(entorno.bitacora.instalaciones.single(), entorno.agenda.instalaciones.single())
    }

    @Test
    fun borrarEsReintentableYElLimiteDelChatSeRespeta() = runTest {
        val entorno = EntornoPrueba()
        val repo = entorno.repo
        repeat(101) {
            repo.agregarMensaje(MensajeChat("$it", true, "Ficticio $it", it.toLong(), AccionSugerida.NINGUNA))
        }
        assertEquals(100, repo.chat.first().size)
        assertEquals("1", repo.chat.first().first().id)
        repo.cargarDatosPrueba()
        entorno.agenda.fallo = IOException("sin servidor")
        assertNotNull(repo.borrarDatos())
        assertEquals(100, repo.chat.first().size)
        entorno.agenda.fallo = null
        assertNull(repo.borrarDatos())
        assertTrue(repo.chat.first().isEmpty())
        assertTrue(repo.registros.first().isEmpty() && repo.citas.first().isEmpty())
    }

    @Test
    fun eliminarAdmiteUn404YComunicaOtrosErrores() = runTest {
        val entorno = EntornoPrueba()
        val registro = RegistroEmocional("demo", 3, "Sueño", "Registro ficticio", 1000L)
        entorno.repo.guardarRegistro(registro, false)

        entorno.bitacora.fallo = HttpException(Response.error<String>(500, ResponseBody.create(null, "error")))
        assertTrue(entorno.repo.eliminarRegistro(registro.id).orEmpty().contains("500"))
        assertEquals(listOf(registro), entorno.repo.registros.first())

        entorno.bitacora.fallo = HttpException(Response.error<String>(404, ResponseBody.create(null, "")))
        assertNull(entorno.repo.eliminarRegistro(registro.id))
        assertTrue(entorno.repo.registros.first().isEmpty())
    }
}
