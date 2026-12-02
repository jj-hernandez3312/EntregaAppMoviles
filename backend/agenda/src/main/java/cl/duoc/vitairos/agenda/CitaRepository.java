package cl.duoc.vitairos.agenda;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class CitaRepository {
    private static final String SELECT = """
        SELECT id, profesional_id, fecha, hora, motivo, estado, creada_millis, recordatorio FROM citas
        """;
    private final JdbcClient jdbc;

    CitaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Cita> listar(UUID instalacion) {
        return jdbc.sql(SELECT + "WHERE instalacion = ? ORDER BY fecha, hora, id")
            .param(instalacion).query(Cita.class).list();
    }

    Optional<Cita> obtener(UUID instalacion, String id, boolean bloquear) {
        return jdbc.sql(SELECT + "WHERE instalacion = ? AND id = ?" + (bloquear ? " FOR UPDATE" : ""))
            .params(instalacion, id).query(Cita.class).optional();
    }

    void insertar(UUID instalacion, Cita cita) {
        jdbc.sql("""
            INSERT INTO citas (instalacion, id, profesional_id, fecha, hora, motivo, estado, creada_millis, recordatorio)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """).params(instalacion, cita.id(), cita.profesionalId(), cita.fecha(), cita.hora(),
            cita.motivo(), cita.estado().name(), cita.creadaMillis(), cita.recordatorio()).update();
    }

    void editar(UUID instalacion, Cita cita) {
        jdbc.sql("""
            UPDATE citas SET profesional_id = ?, fecha = ?, hora = ?, motivo = ?, estado = ?, recordatorio = ?
            WHERE instalacion = ? AND id = ?
            """).params(cita.profesionalId(), cita.fecha(), cita.hora(), cita.motivo(), cita.estado().name(),
            cita.recordatorio(), instalacion, cita.id()).update();
    }

    void reservar(UUID instalacion, Cita cita) {
        jdbc.sql("""
            INSERT INTO reservas_horario (instalacion, cita_id, profesional_id, fecha, hora)
            VALUES (?, ?, ?, ?, ?)
            """).params(instalacion, cita.id(), cita.profesionalId(), cita.fecha(), cita.hora()).update();
    }

    void liberar(UUID instalacion, String id) {
        jdbc.sql("DELETE FROM reservas_horario WHERE instalacion = ? AND cita_id = ?")
            .params(instalacion, id).update();
    }

    boolean eliminar(UUID instalacion, String id) {
        return jdbc.sql("DELETE FROM citas WHERE instalacion = ? AND id = ?")
            .params(instalacion, id).update() == 1;
    }

    void limpiar(UUID instalacion) {
        jdbc.sql("DELETE FROM citas WHERE instalacion = ?").param(instalacion).update();
    }
}
