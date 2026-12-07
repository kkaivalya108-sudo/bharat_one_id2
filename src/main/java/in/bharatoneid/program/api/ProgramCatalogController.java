package in.bharatoneid.program.api;

import java.util.List;
import java.util.UUID;

import in.bharatoneid.program.application.ProgramCatalogService;
import in.bharatoneid.program.persistence.Program;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/programs")
public class ProgramCatalogController {

    private final ProgramCatalogService catalog;

    public ProgramCatalogController(ProgramCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<ProgramResponse> listActivePrograms(@RequestParam(defaultValue = "") String q) {
        return catalog.searchActivePrograms(q).stream().map(ProgramResponse::from).toList();
    }

    public record ProgramResponse(UUID id, String code, String name, String summary) {
        static ProgramResponse from(Program program) {
            return new ProgramResponse(program.getId(), program.getCode(), program.getName(), program.getSummary());
        }
    }
}
