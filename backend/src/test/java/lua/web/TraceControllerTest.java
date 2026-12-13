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

    @Test
    void losPasosLlevanPilaGlobalesHeapYValoresConElFormatoDelContrato() throws Exception {
        trace("local i = 1\nlocal f = 1.5\nlocal s = \"caf\u00e9\"\nlocal b = true\nlocal n = nil\ng = 2\nprint()")
                .andExpect(jsonPath("$.steps[6].line").value(7))
                .andExpect(jsonPath("$.steps[6].stack.length()").value(1))
                .andExpect(jsonPath("$.steps[6].stack[0].name").value("main"))
                .andExpect(jsonPath("$.steps[6].stack[0].line").value(7))
                .andExpect(jsonPath("$.steps[6].stack[0].returnValues").doesNotExist())
                .andExpect(jsonPath("$.steps[6].stack[0].locals[0].name").value("i"))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[0].value.type").value("integer"))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[0].value.value").value(1))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[1].value.type").value("float"))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[1].value.repr").value("1.5"))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[1].value.value").doesNotExist())
                .andExpect(jsonPath("$.steps[6].stack[0].locals[2].value.type").value("string"))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[2].value.value").value("caf\u00e9"))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[3].value.value").value(true))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[4].value.type").value("nil"))
                .andExpect(jsonPath("$.steps[6].stack[0].locals[4].value.value").doesNotExist())
                .andExpect(jsonPath("$.steps[6].globals[0].name").value("g"))
                .andExpect(jsonPath("$.steps[6].globals[0].value.value").value(2))
                .andExpect(jsonPath("$.steps[6].heap").isMap())
                .andExpect(jsonPath("$.steps[0].globals").isArray())
                .andExpect(jsonPath("$.steps[0].stack[0].locals").isArray());
    }

    @Test
    void elHeapSeSerializaComoObjetoDeTablasConEntradasClaveValor() throws Exception {
        trace("local t = {}\nt[1] = 10\nt.k = \"v\"\nprint()")
                .andExpect(jsonPath("$.steps[3].heap.1.type").value("table"))
                .andExpect(jsonPath("$.steps[3].heap.1.entries.length()").value(2))
                .andExpect(jsonPath("$.steps[3].heap.1.entries[0].key.type").value("integer"))
                .andExpect(jsonPath("$.steps[3].heap.1.entries[0].key.value").value(1))
                .andExpect(jsonPath("$.steps[3].heap.1.entries[0].value.value").value(10))
                .andExpect(jsonPath("$.steps[3].heap.1.entries[1].key.value").value("k"))
                .andExpect(jsonPath("$.steps[3].heap.1.entries[1].value.value").value("v"))
                .andExpect(jsonPath("$.steps[0].heap").isEmpty());
    }

    @Test
    void unErrorDeSintaxisEsHttp200ConStatusYSinPasos() throws Exception {
        trace("x = 1 +")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("syntax_error"))
                .andExpect(jsonPath("$.error.line").value(1))
                .andExpect(jsonPath("$.error.message").isNotEmpty())
                .andExpect(jsonPath("$.steps").isEmpty());
    }

    @Test
    void unErrorDeRuntimeEsHttp200ConLosPasosYElPasoError() throws Exception {
        trace("print(1)\nlocal t = nil\nprint(t.x)")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("runtime_error"))
                .andExpect(jsonPath("$.error.line").value(3))
                .andExpect(jsonPath("$.steps.length()").value(4))
                .andExpect(jsonPath("$.steps[3].event").value("error"))
                .andExpect(jsonPath("$.steps[3].line").value(3))
                .andExpect(jsonPath("$.steps[3].stdout").value("1\n"));
    }

    @Test
    void unBucleInfinitoEsHttp200ConStepLimit() throws Exception {
        trace("while true do end")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("step_limit"))
                .andExpect(jsonPath("$.steps.length()").value(1000));
    }

    @Test
    void unaRecursionInfinitaEsHttp200ConRuntimeError() throws Exception {
        trace("function f() return f() end\nf()")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("runtime_error"));
    }

    @Test
    void unaConstruccionNoSoportadaEsHttp200ConTodasLasConstrucciones() throws Exception {
        trace("goto a\nlocal x <const> = 1\n::a::")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("unsupported"))
                .andExpect(jsonPath("$.error.line").value(1))
                .andExpect(jsonPath("$.steps").isEmpty())
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[1].line").value(2));
    }

    @Test
    void errorsSoloApareceEnUnsupported() throws Exception {
        trace("print(1)").andExpect(jsonPath("$.errors").doesNotExist());
    }
}
