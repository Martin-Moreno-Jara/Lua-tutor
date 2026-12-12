package lua.web;

import lua.trace.Trace;
import lua.trace.TraceService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class TraceController {

    private final TraceService service;

    public TraceController(TraceService service) {
        this.service = service;
    }

    @PostMapping("/api/trace")
    public Trace trace(@RequestBody TraceRequest request) {
        if (request.code() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "falta el campo 'code'");
        }
        return service.run(request.code());
    }
}
