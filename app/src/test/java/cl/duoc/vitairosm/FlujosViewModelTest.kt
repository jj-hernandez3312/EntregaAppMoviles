package cl.duoc.vitairosm

import cl.duoc.vitairosm.domain.Disponibilidad
import cl.duoc.vitairosm.model.AccionSugerida
import cl.duoc.vitairosm.model.EstadoCita
import cl.duoc.vitairosm.model.RegistroEmocional
import cl.duoc.vitairosm.viewmodel.AgendaViewModel
import cl.duoc.vitairosm.viewmodel.AuthViewModel
import cl.duoc.vitairosm.viewmodel.InicioViewModel
import cl.duoc.vitairosm.viewmodel.OrientacionViewModel
import cl.duoc.vitairosm.viewmodel.ProximoPaso
import cl.duoc.vitairosm.viewmodel.RegistroViewModel
import cl.duoc.vitairosm.viewmodel.SesionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class FlujosViewModelTest {
    @Before fun configurarMain() { Dispatchers.setMain(StandardTestDispatcher()) }
    @After fun restaurarMain() { Dispatchers.resetMain() }

    @Test
    fun validaCreaPerfilYCompruebaLasCredenciales() = runTest {
        val entorno = EntornoPrueba()
        val auth = AuthViewModel(entorno.repo)
        var ingresos = 0
        auth.iniciarSesion { ingresos++ }
        assertNotNull(auth.login.value.correo.error)
        auth.crearPerfil { fail("El formulario vacío debe rechazarse") }
        assertNotNull(auth.registro.value.errorTerminos)

        auth.onLoginCorreo("demo@example.test")
        auth.onLoginCorreoBlur()
        auth.onLoginClave("Prueba123")
        auth.onLoginClaveBlur()
        auth.iniciarSesion { ingresos++ }
        advanceUntilIdle()
        assertTrue(auth.login.value.errorGeneral.orEmpty().contains("No hay un perfil"))

        auth.onNombre("Ana Prueba")
        auth.onNombreBlur()
        auth.onCorreo("DEMO@example.test")
        auth.onCorreoBlur()
        auth.onEdad("2a5")
        auth.onEdadBlur()
        auth.onClave("Prueba123")
        auth.onClaveBlur()
        auth.onConfirmar("Prueba123")
        auth.onConfirmarBlur()
        auth.onClave("Prueba234")
        assertNotNull(auth.registro.value.confirmar.error)
        auth.onConfirmar("Prueba234")
        auth.onTerminos(true)
        assertEquals(1f, auth.registro.value.progreso, 0.001f)
        auth.crearPerfil { ingresos++ }
        advanceUntilIdle()
        val usuario = checkNotNull(entorno.repo.usuario.first())
        assertEquals(25, usuario.edad)
        assertEquals("demo@example.test", usuario.correo)
        assertNotEquals("Prueba234", usuario.claveHash)

        auth.onLoginClave("ClaveErrada9")
        auth.iniciarSesion { ingresos++ }
        advanceUntilIdle()
        assertEquals("Correo o contraseña incorrectos", auth.login.value.errorGeneral)
        auth.onLoginClave("Prueba234")
        auth.iniciarSesion { ingresos++ }
        advanceUntilIdle()
        assertEquals(2, ingresos)
        assertTrue(entorno.repo.preferencias.first().sesionActiva)
        auth.limpiar()
        assertEquals("", auth.login.value.correo.valor)
    }

    @Test
    fun bitacoraValidaConservaCambiosAlFallarYPermiteEditarYBorrar() = runTest {
        val entorno = EntornoPrueba()
        val vm = RegistroViewModel(entorno.repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.historial.collect {} }
        runCurrent()
        assertEquals("Sin registros.", vm.resumenParaCompartir())

        vm.guardar { fail("No debe guardar un registro vacío") }
        assertNotNull(vm.form.value.errorAnimo)
        vm.onAnimo(4)
        vm.onDominio("Sueño")
        vm.onNotaChange("Nota ficticia de prueba")
        vm.onNotaBlur()
        assertEquals(1f, vm.form.value.progreso, 0.001f)

        entorno.bitacora.fallo = IOException("offline")
        vm.guardar { fail("No debe cerrar el formulario ante un fallo") }
        vm.guardar { fail("Debe ignorar un segundo guardado simultáneo") }
        runCurrent()
        assertNotNull(vm.form.value.errorServidor)
        assertEquals("Nota ficticia de prueba", vm.form.value.nota.valor)
        entorno.bitacora.fallo = null

        var guardado = false
        vm.guardar { riesgo -> guardado = true; assertFalse(riesgo) }
        runCurrent()
        assertTrue(guardado)
        val original = vm.historial.value.registros.single()
        vm.editar(original)
        vm.onNotaChange("Contenido editado")
        vm.guardar {}
        runCurrent()
        assertEquals(original.fechaMillis, vm.historial.value.registros.single().fechaMillis)
        assertTrue(vm.resumenParaCompartir().contains("Contenido editado"))
        vm.setFiltro("Energía")
        runCurrent()
        assertTrue(vm.historial.value.registros.isEmpty())
        vm.setFiltro(null)
        vm.recargar()
        runCurrent()
        vm.eliminar(original.id)
        runCurrent()
        assertEquals(0, vm.historial.value.total)
        vm.limpiarFormulario()
        assertNull(vm.form.value.fechaMillis)
    }

    @Test
    fun agendaRechazaChoquesYPermiteReprogramarCancelarYEliminar() = runTest {
        val entorno = EntornoPrueba()
        val notificaciones = mutableListOf<String>()
        val vm = AgendaViewModel(entorno.repo) { notificaciones += it.id }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        runCurrent()
        vm.confirmarCita { fail("No se admite un formulario vacío") }
        runCurrent()
        assertNotNull(vm.estado.value.form.errorProfesional)

        val fecha = Disponibilidad.fechas(3).last()
        vm.onProfesional(1)
        vm.onFecha(fecha)
        vm.onHora("09:00")
        vm.onMotivoChange("Motivo de prueba")
        vm.onMotivoBlur()
        vm.onPermisoDenegado()
        runCurrent()
        assertNotNull(vm.estado.value.form.avisoPermiso)
        vm.onRecordatorio(true)

        entorno.agenda.fallo = IOException("solo para la prueba")
        vm.confirmarCita { fail("Un fallo no confirma la cita") }
        vm.confirmarCita { fail("Se debe ignorar un segundo guardado en curso") }
        runCurrent()
        assertNotNull(vm.estado.value.form.errorServidor)
        entorno.agenda.fallo = null

        var guardadas = 0
        vm.confirmarCita { guardadas++ }
        runCurrent()
        val cita = vm.estado.value.citas.single()
        assertEquals(listOf(cita.id), notificaciones)

        vm.onProfesional(1)
        vm.onFecha(fecha)
        vm.onHora("09:00")
        vm.onMotivoChange("Segunda cita de prueba")
        vm.confirmarCita { fail("El horario ya está ocupado") }
        runCurrent()
        assertNotNull(vm.estado.value.form.errorHora)

        vm.editar(cita)
        vm.onHora("10:30")
        vm.confirmarCita { guardadas++ }
        runCurrent()
        assertEquals(2, guardadas)
        assertEquals("10:30", vm.estado.value.citas.single().hora)
        assertEquals(1, notificaciones.size)
        vm.recargar()
        vm.cancelar(cita.id)
        runCurrent()
        assertEquals(EstadoCita.CANCELADA, vm.estado.value.citas.single().estado)
        vm.eliminar(cita.id)
        runCurrent()
        assertEquals(emptyList<Any>(), vm.estado.value.citas)
        vm.limpiarFormulario()
    }

    @Test
    fun guardaPreferenciasYCargaOBorraLosEjemplos() = runTest {
        val entorno = EntornoPrueba()
        val vm = SesionViewModel(entorno.repo)
        runCurrent()
        assertTrue(vm.estado.value.cargado)
        vm.confirmarAviso { fail("Debe aceptar el aviso") }
        assertNotNull(vm.estado.value.errorAviso)
        vm.onAvisoChange(true)
        vm.confirmarAviso {}
        vm.onModoOscuro(true)
        vm.onRecordatorios(true)
        runCurrent()
        assertTrue(vm.estado.value.prefs.onboardingAceptado)
        assertTrue(vm.estado.value.prefs.modoOscuro)
        assertTrue(vm.estado.value.prefs.recordatorios)
        vm.onPermisoDenegado()
        runCurrent()
        assertFalse(vm.estado.value.prefs.recordatorios)
        vm.onHoraChange("99:00")
        vm.guardarHora()
        assertNotNull(vm.estado.value.hora.error)
        vm.onHoraChange("21:05")
        vm.onHoraBlur()
        vm.guardarHora()
        runCurrent()
        assertEquals("21:05", vm.estado.value.prefs.horaRecordatorio)

        vm.cargarDatosPrueba()
        vm.cargarDatosPrueba()
        runCurrent()
        assertTrue(entorno.bitacora.registros.isNotEmpty())
        assertTrue(entorno.agenda.citas.isNotEmpty())
        assertEquals(entorno.bitacora.instalaciones, entorno.agenda.instalaciones)
        vm.limpiarMensaje()
        assertNull(vm.estado.value.mensaje)
        vm.importarDatosLocales()
        runCurrent()
        assertTrue(vm.estado.value.mensaje.orEmpty().contains("importados"))
        vm.borrarDatos()
        vm.cerrarSesion {}
        runCurrent()
        assertTrue(entorno.bitacora.registros.isEmpty() && entorno.agenda.citas.isEmpty())
        assertFalse(vm.estado.value.prefs.sesionActiva)
    }

    @Test
    fun orientacionRespondeYReiniciaSuHistorial() = runTest {
        val entorno = EntornoPrueba()
        val vm = OrientacionViewModel(entorno.repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.mensajes.collect {} }
        runCurrent()
        assertEquals(1, vm.mensajes.value.size)
        vm.enviar()
        assertNotNull(vm.ui.value.entrada.error)
        vm.onEntradaChange("Quiero agendar una cita")
        vm.enviar()
        runCurrent()
        assertTrue(vm.ui.value.escribiendo)
        vm.enviar("Ignorar mientras responde")
        advanceUntilIdle()
        assertFalse(vm.ui.value.escribiendo)
        assertEquals(3, vm.mensajes.value.size)
        assertEquals(AccionSugerida.AGENDA, vm.mensajes.value.last().accion)
        vm.enviar("Gracias")
        advanceUntilIdle()
        vm.reiniciar()
        runCurrent()
        assertEquals(1, vm.mensajes.value.size)
    }

    @Test
    fun inicioCalculaLaRachaYProximoPasoConDatosSincronizados() = runTest {
        val entorno = EntornoPrueba()
        val vm = InicioViewModel(entorno.repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        runCurrent()
        assertEquals(ProximoPaso.REGISTRAR, vm.estado.value.proximoPaso)
        val ahora = System.currentTimeMillis()
        entorno.repo.guardarRegistro(RegistroEmocional("hoy", 4, "Sueño", "Registro de hoy", ahora), false)
        entorno.repo.guardarRegistro(RegistroEmocional("ayer", 2, "Energía", "Registro anterior", ahora - 86_400_000L), false)
        runCurrent()
        assertEquals(2, vm.estado.value.racha)
        assertEquals(3f, checkNotNull(vm.estado.value.promedio7d), 0.001f)
        assertEquals(ProximoPaso.EXPLORAR, vm.estado.value.proximoPaso)
        val fecha = LocalDate.now().plusDays(1).toString()
        val cita = cl.duoc.vitairosm.model.Cita("cita", 1, fecha, "09:00", "Motivo", EstadoCita.CONFIRMADA, ahora, false)
        entorno.repo.guardarCita(cita, false)
        runCurrent()
        assertEquals(ProximoPaso.CITA_PROXIMA, vm.estado.value.proximoPaso)
        entorno.repo.cancelarCita(cita.id)
        runCurrent()
        assertEquals(ProximoPaso.EXPLORAR, vm.estado.value.proximoPaso)
    }
}
