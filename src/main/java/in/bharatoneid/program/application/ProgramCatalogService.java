package in.bharatoneid.program.application;

import java.util.List;
import java.util.UUID;

import in.bharatoneid.program.domain.ProgramStatus;
import in.bharatoneid.program.persistence.Program;
import in.bharatoneid.program.persistence.ProgramRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProgramCatalogService {

    private final ProgramRepository programs;

    public ProgramCatalogService(ProgramRepository programs) {
        this.programs = programs;
    }

    @Transactional(readOnly = true)
    public List<Program> listActivePrograms() {
        return programs.findAllByStatusOrderByNameAsc(ProgramStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public List<Program> listAllPrograms() { return programs.findAllByOrderByNameAsc(); }

    @Transactional(readOnly = true)
    public List<Program> searchActivePrograms(String query) {
        String search = query == null ? "" : query.strip();
        if (search.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search text must be 100 characters or fewer");
        }
        return programs.searchByStatus(ProgramStatus.ACTIVE, search);
    }

    @Transactional(readOnly = true)
    public Program findActiveProgram(UUID id) {
        return programs.findByIdAndStatus(id, ProgramStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active program was not found"));
    }
}
