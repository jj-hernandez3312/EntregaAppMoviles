package cl.duoc.vitairos.agenda;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/citas")
class AgendaController {
    private final AgendaService servicio;

    AgendaController(AgendaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/estado")
    Map<String, String> estado() {
        return Map.of("servicio", "agenda", "estado", "ok");
    }

    @GetMapping
    List<Cita> listar(@RequestHeader("X-Instalacion") UUID instalacion) {
        return servicio.listar(instalacion);
    }

    @GetMapping("/{id}")
    Cita obtener(@RequestHeader("X-Instalacion") UUID instalacion, @PathVariable String id) {
        return servicio.obtener(instalacion, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Cita crear(@RequestHeader("X-Instalacion") UUID instalacion, @Valid @RequestBody Cita cita) {
        return servicio.crear(instalacion, cita);
    }

    @PutMapping("/{id}")
    Cita editar(@RequestHeader("X-Instalacion") UUID instalacion, @PathVariable String id,
                 @Valid @RequestBody Cita cita) {
        return servicio.editar(instalacion, id, cita);
    }

    @PatchMapping("/{id}/cancelacion")
    Cita cancelar(@RequestHeader("X-Instalacion") UUID instalacion, @PathVariable String id) {
        return servicio.cancelar(instalacion, id);
    }

    @PostMapping("/importacion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void importar(@RequestHeader("X-Instalacion") UUID instalacion, @Valid @RequestBody Importacion cuerpo) {
        servicio.importar(instalacion, cuerpo.elementos());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void eliminar(@RequestHeader("X-Instalacion") UUID instalacion, @PathVariable String id) {
        servicio.eliminar(instalacion, id);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void limpiar(@RequestHeader("X-Instalacion") UUID instalacion) {
        servicio.limpiar(instalacion);
    }

    record Importacion(@NotNull @Size(max = 100) List<@NotNull @Valid Cita> elementos) {}
}
