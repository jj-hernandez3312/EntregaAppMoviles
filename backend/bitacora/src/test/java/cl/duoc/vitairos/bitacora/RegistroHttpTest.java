package cl.duoc.vitairos.bitacora;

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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:bitacora-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
class RegistroHttpTest {
    private static final String API = "/api/registros";
    private static final String HEADER = "X-Instalacion";
    private final UUID instalacion = UUID.randomUUID();

    @Autowired MockMvc http;
    @Autowired ObjectMapper json;

    @Test
    void creaEditaAislaYElimina() throws Exception {
        String id = UUID.randomUUID().toString();
        var registro = new Registro(id, 4, "Sueño", "Nota de ejemplo", 1000L);
        http.perform(cuerpo(post(API), instalacion, registro)).andExpect(status().isCreated());
        http.perform(cuerpo(post(API), instalacion, registro)).andExpect(status().isCreated());
        http.perform(get(API).header(HEADER, instalacion)).andExpect(jsonPath("$.length()").value(1));
        var edicion = new Registro(id, 2, "Estrés", "Nota corregida", 2000L);
        http.perform(cuerpo(put(API + "/" + id), instalacion, edicion))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fechaMillis").value(1000));
        http.perform(get(API + "/" + id).header(HEADER, UUID.randomUUID())).andExpect(status().isNotFound());
        http.perform(delete(API + "/" + id).header(HEADER, instalacion)).andExpect(status().isNoContent());
        http.perform(get(API).header(HEADER, instalacion)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void validaEImportaSinSobrescribir() throws Exception {
        String id = UUID.randomUUID().toString();
        var invalido = new Registro(id, 8, "Sueño", "Nota original", 1000L);
        http.perform(cuerpo(post(API), instalacion, invalido)).andExpect(status().isBadRequest());
        http.perform(get(API)).andExpect(status().isBadRequest());
        var original = new Registro(id, 4, "Sueño", "Nota original", 1000L);
        var lote = new RegistroController.Importacion(List.of(original));
        http.perform(cuerpo(post(API + "/importacion"), instalacion, lote)).andExpect(status().isNoContent());
        var editado = new Registro(id, 3, "Sueño", "Nota editada", 1000L);
        http.perform(cuerpo(put(API + "/" + id), instalacion, editado)).andExpect(status().isOk());
        http.perform(cuerpo(post(API + "/importacion"), instalacion, lote)).andExpect(status().isNoContent());
        http.perform(get(API + "/" + id).header(HEADER, instalacion)).andExpect(jsonPath("$.nota").value("Nota editada"));
    }

    private MockHttpServletRequestBuilder cuerpo(MockHttpServletRequestBuilder peticion, UUID id, Object datos)
            throws Exception {
        return peticion.header(HEADER, id).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(datos));
    }
}
