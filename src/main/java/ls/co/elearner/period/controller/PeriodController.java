package ls.co.elearner.period.controller;

import jakarta.validation.Valid;
import java.util.List;
import ls.co.elearner.period.dto.CreatePeriodRequest;
import ls.co.elearner.period.dto.PeriodResponse;
import ls.co.elearner.period.dto.UpdatePeriodRequest;
import ls.co.elearner.period.mapper.PeriodMapper;
import ls.co.elearner.period.service.PeriodService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/periods")
public class PeriodController {

    private final PeriodService periodService;

    public PeriodController(PeriodService periodService) {
        this.periodService = periodService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PeriodResponse createPeriod(@Valid @RequestBody CreatePeriodRequest request) {
        return PeriodMapper.toResponse(periodService.createPeriod(request));
    }

    @GetMapping
    public List<PeriodResponse> listPeriods(@RequestParam Long accountId) {
        return periodService.listPeriods(accountId).stream().map(PeriodMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public PeriodResponse getPeriod(@PathVariable Long id) {
        return PeriodMapper.toResponse(periodService.getPeriod(id));
    }

    @PutMapping("/{id}")
    public PeriodResponse updatePeriod(@PathVariable Long id,
                                       @Valid @RequestBody UpdatePeriodRequest request) {
        return PeriodMapper.toResponse(periodService.updatePeriod(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePeriod(@PathVariable Long id, @RequestParam Long accountId) {
        periodService.deletePeriod(id, accountId);
    }
}
