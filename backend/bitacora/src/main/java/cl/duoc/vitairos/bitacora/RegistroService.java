package cl.duoc.vitairos.bitacora;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class RegistroService {
    private final RegistroRepository registros;

    RegistroService(RegistroRepository registros) {
        this.registros = registros;
    }

    List<Registro> listar(UUID instalacion) {
        return registros.listar(instalacion);
    }

    Registro obtener(UUID instalacion, String id) {
        return registros.obtener(instalacion, id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "El registro ya no existe"));
    }

    @Transactional
    Registro crear(UUID instalacion, Registro nuevo) {
        validarNota(nuevo);
        try {
            registros.insertar(instalacion, nuevo);
        } catch (DuplicateKeyException ex) {
            Registro existente = obtener(instalacion, nuevo.id());
            if (existente.animo().equals(nuevo.animo()) && existente.dominio().equals(nuevo.dominio())
                    && existente.nota().equals(nuevo.nota().trim())) return existente;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El identificador ya existe", ex);
        }
        return obtener(instalacion, nuevo.id());
    }

    @Transactional
    Registro editar(UUID instalacion, String id, Registro registro) {
        validarNota(registro);
        if (!id.equals(registro.id())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El identificador no coincide");
        }
        if (!registros.editar(instalacion, registro)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El registro ya no existe");
        }
        return obtener(instalacion, id);
    }

    @Transactional
    void importar(UUID instalacion, List<Registro> anteriores) {
        for (Registro registro : anteriores) {
            validarNota(registro);
            if (registros.obtener(instalacion, registro.id()).isEmpty()) {
                registros.insertar(instalacion, registro);
            }
        }
    }

    @Transactional
    void eliminar(UUID instalacion, String id) {
        if (!registros.eliminar(instalacion, id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El registro ya no existe");
        }
    }

    @Transactional
    void limpiar(UUID instalacion) {
        registros.limpiar(instalacion);
    }

    private void validarNota(Registro registro) {
        if (registro.nota().trim().length() < 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe al menos 5 caracteres");
        }
    }
}
