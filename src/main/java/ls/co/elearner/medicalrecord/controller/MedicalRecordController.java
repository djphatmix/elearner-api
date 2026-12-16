package ls.co.elearner.medicalrecord.controller;

import jakarta.validation.Valid;
import ls.co.elearner.medicalrecord.dto.CreateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.dto.MedicalRecordResponse;
import ls.co.elearner.medicalrecord.dto.UpdateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.mapper.MedicalRecordMapper;
import ls.co.elearner.medicalrecord.service.MedicalRecordService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/learners/{learnerId}/medical-records")
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void addMedicalRecord(@PathVariable Long learnerId,
                                  @Valid @RequestBody CreateMedicalRecordRequest createMedicalRecordRequest) {
        medicalRecordService.addMedicalRecord(learnerId, createMedicalRecordRequest);
    }

    @GetMapping
    public ResponseEntity<MedicalRecordResponse> getMedicalRecord(@PathVariable Long learnerId) {
        return ResponseEntity.ok(medicalRecordService.findMedicalRecordByLearnerId(learnerId)
                .map(MedicalRecordMapper::toResponse)
                .orElse(null));
    }

    @PutMapping
    public void updateMedicalRecord(@PathVariable Long learnerId,
                                     @Valid @RequestBody UpdateMedicalRecordRequest updateMedicalRecordRequest) {
        medicalRecordService.updateMedicalRecord(learnerId, updateMedicalRecordRequest);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedicalRecord(@PathVariable Long learnerId) {
        medicalRecordService.deleteMedicalRecord(learnerId);
    }
}
