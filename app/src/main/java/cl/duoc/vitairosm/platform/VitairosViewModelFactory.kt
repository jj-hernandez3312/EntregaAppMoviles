package cl.duoc.vitairosm.platform

import android.content.Context
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.vitairosm.data.VitairosRepository
import cl.duoc.vitairosm.model.Catalogos
import cl.duoc.vitairosm.util.Notificaciones
import cl.duoc.vitairosm.viewmodel.AgendaViewModel
import cl.duoc.vitairosm.viewmodel.AuthViewModel
import cl.duoc.vitairosm.viewmodel.InicioViewModel
import cl.duoc.vitairosm.viewmodel.OrientacionViewModel
import cl.duoc.vitairosm.viewmodel.RegistroViewModel
import cl.duoc.vitairosm.viewmodel.SesionViewModel

internal fun fabricaVitairos(context: Context) = viewModelFactory {
    val app = context.applicationContext
    val repo = VitairosRepository(app)
    initializer { AuthViewModel(repo) }
    initializer { InicioViewModel(repo) }
    initializer { OrientacionViewModel(repo) }
    initializer { RegistroViewModel(repo) }
    initializer { SesionViewModel(repo) }
    initializer {
        AgendaViewModel(repo) { cita ->
            val profesional = Catalogos.profesional(cita.profesionalId)?.nombre.orEmpty()
            Notificaciones.mostrar(
                app,
                cita.id.hashCode(),
                "Cita confirmada",
                "$profesional · ${cita.fecha} a las ${cita.hora} (simulado)"
            )
        }
    }
}
