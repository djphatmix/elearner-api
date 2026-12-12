package ls.co.elearner.term.controller;

import jakarta.validation.Valid;
import java.util.List;
import ls.co.elearner.term.dto.CreateTermRequest;
import ls.co.elearner.term.dto.TermResponse;
import ls.co.elearner.term.dto.UpdateTermRequest;
import ls.co.elearner.term.mapper.TermMapper;
import ls.co.elearner.term.service.TermService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/terms")
public class TermController {

    private final TermService termService;

    public TermController(TermService termService) {
        this.termService = termService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TermResponse createTerm(@Valid @RequestBody CreateTermRequest request) {
        return TermMapper.toResponse(termService.createTerm(request));
    }

    @GetMapping
    public List<TermResponse> listTerms(@RequestParam Long accountId,
                                        @RequestParam(required = false) Integer year) {
        return termService.listTerms(accountId, year).stream().map(TermMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public TermResponse getTerm(@PathVariable Long id) {
        return TermMapper.toResponse(termService.getTerm(id));
    }

    @PutMapping("/{id}")
    public TermResponse updateTerm(@PathVariable Long id, @Valid @RequestBody UpdateTermRequest request) {
        return TermMapper.toResponse(termService.updateTerm(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTerm(@PathVariable Long id, @RequestParam Long accountId) {
        termService.deleteTerm(id, accountId);
    }
}
