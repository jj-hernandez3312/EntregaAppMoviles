package cl.duoc.vitairosm

import cl.duoc.vitairosm.data.LecturasRepository
import cl.duoc.vitairosm.data.TemaLectura
import cl.duoc.vitairosm.data.remote.LibroOpenLibrary
import cl.duoc.vitairosm.data.remote.OpenLibraryApi
import cl.duoc.vitairosm.data.remote.RespuestaOpenLibrary
import cl.duoc.vitairosm.data.remote.VitairosApi
import cl.duoc.vitairosm.viewmodel.RecursosViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LecturasTest {
    private class API : OpenLibraryApi {
        var respuesta = RespuestaOpenLibrary(null)
        val consultas = mutableListOf<String>()
        var fallo = false
        var demora = 0L

        override suspend fun buscar(consulta: String): RespuestaOpenLibrary {
            consultas += consulta
            delay(demora)
            if (fallo) throw IOException("sin red")
            return respuesta
        }
    }

    @Test
    fun filtraFichasInvalidasDeduplicaYConservaUnCacheTemporal() = runTest {
        var reloj = 1000L
        val api = API()
        val repo = LecturasRepository(api) { reloj }
        api.respuesta = RespuestaOpenLibrary(listOf(
            LibroOpenLibrary(null, "Sin identificador", null),
            LibroOpenLibrary("/works/OL1W", "  ", null),
            LibroOpenLibrary("https://no-valido.test/", "Enlace externo", null),
            LibroOpenLibrary("/works/OL12W", " Título de prueba ", listOf(" A ", null, "", "A", "B")),
            LibroOpenLibrary("OL12W", "Duplicado", null),
            LibroOpenLibrary("OL13W", "Sin autor", null)
        ))
        val libros = repo.buscar(TemaLectura.HABITOS)
        assertEquals(listOf("Título de prueba", "Sin autor"), libros.map { it.titulo })
        assertEquals(listOf("A", "B"), libros.first().autores)
        assertEquals("https://openlibrary.org/works/OL12W", libros.first().url)
        assertEquals(libros, repo.buscar(TemaLectura.HABITOS))
        assertEquals(1, api.consultas.size)
        reloj += 300_001L
        repo.buscar(TemaLectura.HABITOS)
        assertEquals(2, api.consultas.size)
    }

    @Test
    fun viewModelOfreceReintentoYMantieneElTemaVigente() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val api = API().apply { fallo = true; demora = 100 }
            val vm = RecursosViewModel(LecturasRepository(api))
            vm.iniciar()
            vm.iniciar()
            runCurrent()
            assertTrue(vm.lecturas.value.cargando)
            advanceUntilIdle()
            assertNotNull(vm.lecturas.value.error)
            vm.iniciar()
            assertFalse(vm.lecturas.value.cargando)
            api.fallo = false
            vm.reintentar()
            runCurrent()
            vm.seleccionar(TemaLectura.SUENO)
            advanceUntilIdle()
            assertEquals(TemaLectura.SUENO, vm.lecturas.value.tema)
            assertTrue(vm.lecturas.value.consultado)
            assertTrue(vm.lecturas.value.resultados.isEmpty())
            assertNull(vm.lecturas.value.error)
            api.respuesta = RespuestaOpenLibrary(listOf(LibroOpenLibrary("/works/OL42W", "Prueba", listOf("Autor"))))
            vm.seleccionar(TemaLectura.ESTRES)
            advanceUntilIdle()
            assertEquals("Prueba", vm.lecturas.value.resultados.single().titulo)
            assertEquals(listOf("habits", "habits", "sleep habits", "stress management"), api.consultas)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun contratoPublicoDeOpenLibrary() = runTest {
        assumeTrue(System.getenv("VITAIROS_TEST_OPENLIBRARY") == "1")
        val libros = LecturasRepository(VitairosApi.openLibrary).buscar(TemaLectura.ESTRES)
        assertTrue(libros.isNotEmpty())
        assertTrue(libros.all { it.url.startsWith("https://openlibrary.org/works/") })
    }
}
