package cl.duoc.vitairos.bitacora;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/registros")
class RegistroController {
    private final RegistroService servicio;

    RegistroController(RegistroService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/estado")
    Map<String, String> estado() {
        return Map.of("servicio", "bitacora", "estado", "ok");
    }

    @GetMapping
    List<Registro> listar(@RequestHeader("X-Instalacion") UUID instalacion) {
        return servicio.listar(instalacion);
    }

    @GetMapping("/{id}")
    Registro obtener(@RequestHeader("X-Instalacion") UUID instalacion, @PathVariable String id) {
        return servicio.obtener(instalacion, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Registro crear(@RequestHeader("X-Instalacion") UUID instalacion, @Valid @RequestBody Registro registro) {
        return servicio.crear(instalacion, registro);
    }

    @PutMapping("/{id}")
    Registro editar(@RequestHeader("X-Instalacion") UUID instalacion, @PathVariable String id,
                    @Valid @RequestBody Registro registro) {
        return servicio.editar(instalacion, id, registro);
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

    record Importacion(@NotNull @Size(max = 100) List<@NotNull @Valid Registro> elementos) {}
}
