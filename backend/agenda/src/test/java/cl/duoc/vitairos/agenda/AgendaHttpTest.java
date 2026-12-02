package cl.duoc.vitairos.agenda;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:agenda-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
class AgendaHttpTest {
    private static final String API = "/api/citas";
    private static final String HEADER = "X-Instalacion";
    private final UUID instalacion = UUID.randomUUID();

    @Autowired MockMvc http;
    @Autowired ObjectMapper json;

    private final LocalDate lunes = LocalDate.now(ZoneId.of("America/Santiago"))
        .with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));

    @Test
    void creaReprogramaCancelaYLiberaElHorario() throws Exception {
        Cita original = cita(lunes, "09:00");
        http.perform(cuerpo(post(API), instalacion, original)).andExpect(status().isCreated())
            .andExpect(jsonPath("$.estado").value("CONFIRMADA"));
        http.perform(cuerpo(post(API), instalacion, original)).andExpect(status().isCreated());
        Cita cambio = cambiarHora(original, "10:30");
        http.perform(cuerpo(put(API + "/" + original.id()), instalacion, cambio))
            .andExpect(status().isOk()).andExpect(jsonPath("$.hora").value("10:30"));
        http.perform(patch(API + "/" + original.id() + "/cancelacion").header(HEADER, instalacion))
            .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADA"));
        http.perform(cuerpo(post(API), UUID.randomUUID(), cita(lunes, "10:30"))).andExpect(status().isCreated());
        http.perform(delete(API + "/" + original.id()).header(HEADER, instalacion)).andExpect(status().isNoContent());
        http.perform(get(API).header(HEADER, instalacion)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void evitaChoquesYConservaLaReservaSiFallaUnaEdicion() throws Exception {
        LocalDate fecha = lunes.plusDays(1);
        Cita original = cita(fecha, "10:30");
        UUID otra = UUID.randomUUID();
        http.perform(cuerpo(post(API), instalacion, cita(fecha, "09:00"))).andExpect(status().isCreated());
        http.perform(cuerpo(post(API), otra, original)).andExpect(status().isCreated());
        http.perform(cuerpo(post(API), otra, cita(fecha, "09:00"))).andExpect(status().isConflict());
        http.perform(cuerpo(put(API + "/" + original.id()), otra, cambiarHora(original, "09:00")))
            .andExpect(status().isConflict());
        http.perform(get(API + "/" + original.id()).header(HEADER, otra)).andExpect(jsonPath("$.hora").value("10:30"));
        http.perform(cuerpo(post(API), UUID.randomUUID(), cita(fecha, "10:30"))).andExpect(status().isConflict());
        http.perform(get(API + "/" + original.id()).header(HEADER, instalacion)).andExpect(status().isNotFound());
    }

    @Test
    void rechazaCitaPasadaYPermiteImportarlaComoHistorial() throws Exception {
        Cita anterior = cita(lunes.minusWeeks(2), "09:00");
        http.perform(cuerpo(post(API), instalacion, anterior)).andExpect(status().isBadRequest());
        http.perform(cuerpo(post(API), instalacion, cita(lunes.plusDays(6), "09:00"))).andExpect(status().isBadRequest());
        var lote = new AgendaController.Importacion(List.of(anterior));
        http.perform(cuerpo(post(API + "/importacion"), instalacion, lote)).andExpect(status().isNoContent());
        http.perform(cuerpo(post(API + "/importacion"), instalacion, lote)).andExpect(status().isNoContent());
        http.perform(get(API).header(HEADER, instalacion)).andExpect(jsonPath("$.length()").value(1));
    }

    private Cita cita(LocalDate fecha, String hora) {
        return new Cita(UUID.randomUUID().toString(), 1, fecha.toString(), hora, "Motivo de prueba",
            Cita.Estado.PENDIENTE, 1000L, false);
    }

    private Cita cambiarHora(Cita original, String hora) {
        return new Cita(original.id(), original.profesionalId(), original.fecha(), hora, original.motivo(),
            original.estado(), original.creadaMillis(), original.recordatorio());
    }


    private MockHttpServletRequestBuilder cuerpo(MockHttpServletRequestBuilder peticion, UUID id, Object datos)
            throws Exception {
        return peticion.header(HEADER, id).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(datos));
    }
}
