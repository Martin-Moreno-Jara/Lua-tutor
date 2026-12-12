package lua.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import lua.trace.TraceService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** POST /api/trace: ejecuta el código recibido y devuelve la traza (formato en docs/trace-format.md). */
@WebMvcTest(TraceController.class)
@Import(TraceService.class)
class TraceControllerTest {

    @Autowired
    private MockMvc mvc;

    /** Envía {"code": code} con el JSON bien escapado. */
    private ResultActions trace(String code) throws Exception {
        String json = "{\"code\":" + new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(code) + "}";
        return mvc.perform(post("/api/trace").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void devuelveStatusOkErrorNuloYUnPasoPorSentenciaMasElFinal() throws Exception {
        trace("print(\"a\")\nprint(\"b\")")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.error").doesNotExist())
                .andExpect(jsonPath("$.steps.length()").value(3))
                .andExpect(jsonPath("$.steps[0].line").value(1))
                .andExpect(jsonPath("$.steps[0].event").value("line"))
                .andExpect(jsonPath("$.steps[0].stdout").value(""))
                .andExpect(jsonPath("$.steps[1].line").value(2))
                .andExpect(jsonPath("$.steps[1].stdout").value("a\n"))
                .andExpect(jsonPath("$.steps[2].event").value("end"))
                .andExpect(jsonPath("$.steps[2].line").isEmpty())
                .andExpect(jsonPath("$.steps[2].stdout").value("a\nb\n"));
    }

    @Test
    void dosPeticionesSeguidasNoMezclanSuSalida() throws Exception {
        trace("print(\"uno\")").andExpect(jsonPath("$.steps[1].stdout").value("uno\n"));
        trace("print(\"dos\")").andExpect(jsonPath("$.steps[1].stdout").value("dos\n"));
    }

    @Test
    void losAcentosDelProgramaLlegaranIgualAlStdout() throws Exception {
        // El intérprete trabaja con bytes (ISO-8859-1); el endpoint traduce de y hacia UTF-8.
        trace("print(\"café ñ\")")
                .andExpect(jsonPath("$.steps[1].stdout").value("café ñ\n"));
    }

    @Test
    void unProgramaVacioSoloTieneElPasoFinal() throws Exception {
        trace("")
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.steps.length()").value(1))
                .andExpect(jsonPath("$.steps[0].event").value("end"));
    }

    @Test
    void sinCampoCodeEsUnaPeticionInvalida() throws Exception {
        mvc.perform(post("/api/trace").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
