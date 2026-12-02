package cl.duoc.vitairos.bitacora;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RegistroRepository {
    private final JdbcClient jdbc;

    RegistroRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Registro> listar(UUID instalacion) {
        return jdbc.sql("""
            SELECT id, animo, dominio, nota, fecha_millis FROM registros
            WHERE instalacion = ? ORDER BY fecha_millis DESC, id
            """).param(instalacion).query(Registro.class).list();
    }

    Optional<Registro> obtener(UUID instalacion, String id) {
        return jdbc.sql("""
            SELECT id, animo, dominio, nota, fecha_millis FROM registros
            WHERE instalacion = ? AND id = ?
            """).params(instalacion, id).query(Registro.class).optional();
    }

    void insertar(UUID instalacion, Registro registro) {
        jdbc.sql("""
            INSERT INTO registros (instalacion, id, animo, dominio, nota, fecha_millis)
            VALUES (?, ?, ?, ?, ?, ?)
            """).params(instalacion, registro.id(), registro.animo(), registro.dominio(),
            registro.nota().trim(), registro.fechaMillis()).update();
    }

    boolean editar(UUID instalacion, Registro registro) {
        return jdbc.sql("""
            UPDATE registros SET animo = ?, dominio = ?, nota = ? WHERE instalacion = ? AND id = ?
            """).params(registro.animo(), registro.dominio(), registro.nota().trim(),
            instalacion, registro.id()).update() == 1;
    }

    boolean eliminar(UUID instalacion, String id) {
        return jdbc.sql("DELETE FROM registros WHERE instalacion = ? AND id = ?")
            .params(instalacion, id).update() == 1;
    }

    void limpiar(UUID instalacion) {
        jdbc.sql("DELETE FROM registros WHERE instalacion = ?").param(instalacion).update();
    }
}
