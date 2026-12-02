package cl.duoc.vitairosm

import cl.duoc.vitairosm.data.remote.ColeccionRemota
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class ColeccionRemotaTest {
    @Test
    fun unErrorConservaLaListaYPermiteReintentar() = runBlocking {
        val coleccion = ColeccionRemota<String>("Bitácora")
        assertNull(coleccion.ejecutar { listOf("anterior") })
        assertNotNull(coleccion.ejecutar { throw IOException("sin conexión") })
        assertEquals(listOf("anterior"), coleccion.estado.value.datos)
        assertFalse(coleccion.estado.value.cargando)

        assertNull(coleccion.ejecutar { it + "nuevo" })
        assertEquals(listOf("anterior", "nuevo"), coleccion.estado.value.datos)
        assertNull(coleccion.estado.value.error)
    }
}
