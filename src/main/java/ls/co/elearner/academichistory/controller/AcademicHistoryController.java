package ls.co.elearner.academichistory.controller;

import jakarta.validation.Valid;
import ls.co.elearner.academichistory.dto.CreateAcademicHistoryRequest;
import ls.co.elearner.academichistory.dto.AcademicHistoryResponse;
import ls.co.elearner.academichistory.dto.UpdateAcademicHistoryRequest;
import ls.co.elearner.academichistory.mapper.AcademicHistoryMapper;
import ls.co.elearner.academichistory.service.AcademicHistoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/learners/{learnerId}/academic-history")
public class AcademicHistoryController {

    private final AcademicHistoryService academicHistoryService;

    public AcademicHistoryController(AcademicHistoryService academicHistoryService) {
        this.academicHistoryService = academicHistoryService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void addAcademicHistory(@PathVariable Long learnerId, @Valid @RequestBody CreateAcademicHistoryRequest createAcademicHistoryRequest) {
        academicHistoryService.addAcademicHistory(learnerId, createAcademicHistoryRequest);
    }

    @GetMapping
    public ResponseEntity<AcademicHistoryResponse> getAcademicHistory(@PathVariable Long learnerId) {
        return ResponseEntity.ok(academicHistoryService.findAcademicHistoryByLearnerId(learnerId)
                .map(AcademicHistoryMapper::toResponse)
                .orElse(null));
    }

    @PutMapping
    public void updateAcademicHistory(@PathVariable Long learnerId, @Valid @RequestBody UpdateAcademicHistoryRequest updateAcademicHistoryRequest) {
        academicHistoryService.updateAcademicHistory(learnerId, updateAcademicHistoryRequest);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAcademicHistory(@PathVariable Long learnerId) {
        academicHistoryService.deleteAcademicHistory(learnerId);
    }

}