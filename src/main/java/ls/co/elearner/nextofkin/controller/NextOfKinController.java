package ls.co.elearner.nextofkin.controller;

import jakarta.validation.Valid;
import ls.co.elearner.nextofkin.dto.CreateNextOfKinRequest;
import ls.co.elearner.nextofkin.dto.NextOfKinResponse;
import ls.co.elearner.nextofkin.dto.UpdateNextOfKinRequest;
import ls.co.elearner.nextofkin.mapper.NextOfKinMapper;
import ls.co.elearner.nextofkin.service.NextOfKinService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/learners/{learnerId}/next-of-kin")
public class NextOfKinController {

    private final NextOfKinService nextOfKinService;

    public NextOfKinController(NextOfKinService nextOfKinService) {
        this.nextOfKinService = nextOfKinService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void addNextOfKin(@PathVariable Long learnerId,
                              @Valid @RequestBody CreateNextOfKinRequest createNextOfKinRequest) {
        nextOfKinService.addNextOfKin(learnerId, createNextOfKinRequest);
    }

    @GetMapping
    public List<NextOfKinResponse> listNextOfKin(@PathVariable Long learnerId) {
        return NextOfKinMapper.toResponseList(nextOfKinService.listNextOfKin(learnerId));
    }

    @PutMapping("/{nextOfKinId}")
    public void updateNextOfKin(@PathVariable Long learnerId,
                                 @PathVariable Long nextOfKinId,
                                 @Valid @RequestBody UpdateNextOfKinRequest updateNextOfKinRequest) {
        nextOfKinService.updateNextOfKin(learnerId, nextOfKinId, updateNextOfKinRequest);
    }

    @DeleteMapping("/{nextOfKinId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNextOfKin(@PathVariable Long learnerId, @PathVariable Long nextOfKinId) {
        nextOfKinService.deleteNextOfKin(learnerId, nextOfKinId);
    }
}
