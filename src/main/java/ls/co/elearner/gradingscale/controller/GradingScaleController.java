package ls.co.elearner.gradingscale.controller;

import jakarta.validation.Valid;
import java.util.List;
import ls.co.elearner.gradingscale.dto.GradeBandResponse;
import ls.co.elearner.gradingscale.dto.ReplaceGradingScaleRequest;
import ls.co.elearner.gradingscale.mapper.GradingScaleMapper;
import ls.co.elearner.gradingscale.service.GradingScaleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grading-scale")
public class GradingScaleController {

    private final GradingScaleService gradingScaleService;

    public GradingScaleController(GradingScaleService gradingScaleService) {
        this.gradingScaleService = gradingScaleService;
    }

    @GetMapping
    public List<GradeBandResponse> listGradingScale(@RequestParam Long accountId) {
        return gradingScaleService.listGradingScale(accountId).stream()
                .map(GradingScaleMapper::toResponse)
                .toList();
    }

    @PutMapping
    public List<GradeBandResponse> replaceGradingScale(@Valid @RequestBody ReplaceGradingScaleRequest request) {
        return gradingScaleService.replaceGradingScale(request.accountId(), request.bands()).stream()
                .map(GradingScaleMapper::toResponse)
                .toList();
    }
}
