package cl.duoc.vitairos.agenda;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class AgendaService {
    private static final Map<Integer, List<String>> HORARIOS = Map.of(
        1, List.of("09:00", "10:30", "15:00", "16:30"),
        2, List.of("08:30", "11:00", "14:30", "17:00"),
        3, List.of("10:00", "12:00", "15:30", "18:00"),
        4, List.of("09:30", "13:00", "16:00", "19:00")
    );

    private final CitaRepository citas;
    private final ZoneId zona;

    AgendaService(CitaRepository citas, @Value("${vitairos.zona:America/Santiago}") String zona) {
        this.citas = citas;
        this.zona = ZoneId.of(zona);
    }

    List<Cita> listar(UUID instalacion) {
        return citas.listar(instalacion);
    }

    Cita obtener(UUID instalacion, String id) {
        return obtener(instalacion, id, false);
    }

    @Transactional
    Cita crear(UUID instalacion, Cita solicitada) {
        Cita nueva = normalizar(solicitada, Cita.Estado.CONFIRMADA, solicitada.creadaMillis());
        var existente = citas.obtener(instalacion, nueva.id(), false);
        if (existente.isPresent()) {
            Cita guardada = existente.get();
            if (mismosDatos(guardada, nueva) && guardada.estado() == Cita.Estado.CONFIRMADA) return guardada;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El identificador ya existe");
        }
        validarHorario(nueva, false);
        try {
            citas.insertar(instalacion, nueva);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El identificador ya existe", ex);
        }
        reservar(instalacion, nueva);
        return nueva;
    }

    @Transactional
    Cita editar(UUID instalacion, String id, Cita solicitada) {
        if (!id.equals(solicitada.id())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El identificador no coincide");
        }
        Cita anterior = obtener(instalacion, id, true);
        if (anterior.estado() == Cita.Estado.CANCELADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cita está cancelada");
        }
        Cita nueva = normalizar(solicitada, anterior.estado(), anterior.creadaMillis());
        validarHorario(nueva, mismoHorario(anterior, nueva));
        citas.liberar(instalacion, id);
        citas.editar(instalacion, nueva);
        reservar(instalacion, nueva);
        return nueva;
    }

    @Transactional
    Cita cancelar(UUID instalacion, String id) {
        Cita anterior = obtener(instalacion, id, true);
        Cita cancelada = normalizar(anterior, Cita.Estado.CANCELADA, anterior.creadaMillis());
        citas.liberar(instalacion, id);
        citas.editar(instalacion, cancelada);
        return cancelada;
    }

    @Transactional
    void importar(UUID instalacion, List<Cita> anteriores) {
        for (Cita anterior : anteriores) {
            if (citas.obtener(instalacion, anterior.id(), false).isPresent()) continue;
            Cita.Estado estado = anterior.estado() == Cita.Estado.PENDIENTE
                ? Cita.Estado.CONFIRMADA : anterior.estado();
            Cita cita = normalizar(anterior, estado, anterior.creadaMillis());
            validarHorario(cita, true);
            citas.insertar(instalacion, cita);
            if (cita.estado() != Cita.Estado.CANCELADA) reservar(instalacion, cita);
        }
    }

    @Transactional
    void eliminar(UUID instalacion, String id) {
        if (!citas.eliminar(instalacion, id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La cita ya no existe");
        }
    }

    @Transactional
    void limpiar(UUID instalacion) {
        citas.limpiar(instalacion);
    }

    private Cita obtener(UUID instalacion, String id, boolean bloquear) {
        return citas.obtener(instalacion, id, bloquear).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "La cita ya no existe"));
    }

    private Cita normalizar(Cita cita, Cita.Estado estado, long creadaMillis) {
        String motivo = cita.motivo().trim();
        if (motivo.length() < 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe al menos 5 caracteres");
        }
        return new Cita(cita.id(), cita.profesionalId(), cita.fecha(), cita.hora(), motivo,
            estado, creadaMillis, cita.recordatorio());
    }

    private void validarHorario(Cita cita, boolean admitirHistorico) {
        try {
            LocalDate fecha = LocalDate.parse(cita.fecha());
            LocalTime hora = LocalTime.parse(cita.hora());
            if (admitirHistorico) return;
            if (fecha.getDayOfWeek() == DayOfWeek.SUNDAY
                    || !HORARIOS.getOrDefault(cita.profesionalId(), List.of()).contains(cita.hora())
                    || LocalDateTime.of(fecha, hora).isBefore(LocalDateTime.now(zona))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige un horario futuro válido");
            }
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fecha u hora no válida", ex);
        }
    }

    private void reservar(UUID instalacion, Cita cita) {
        try {
            citas.reservar(instalacion, cita);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese horario ya está ocupado", ex);
        }
    }

    private boolean mismoHorario(Cita primera, Cita segunda) {
        return primera.profesionalId().equals(segunda.profesionalId())
            && primera.fecha().equals(segunda.fecha()) && primera.hora().equals(segunda.hora());
    }

    private boolean mismosDatos(Cita primera, Cita segunda) {
        return mismoHorario(primera, segunda) && primera.motivo().equals(segunda.motivo())
            && primera.recordatorio().equals(segunda.recordatorio());
    }
}
