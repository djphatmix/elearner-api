package ls.co.elearner.timetable.controller;

import jakarta.validation.Valid;
import ls.co.elearner.timetable.dto.ClassTimetableEntryResponse;
import ls.co.elearner.timetable.dto.TimetableLessonRequest;
import ls.co.elearner.timetable.mapper.TimetableMapper;
import ls.co.elearner.timetable.service.ClassTimetableService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/timetable")
public class TimetableController {

    private final ClassTimetableService classTimetableService;

    public TimetableController(ClassTimetableService classTimetableService) {
        this.classTimetableService = classTimetableService;
    }

    @GetMapping
    public List<ClassTimetableEntryResponse> listTimetable(@RequestParam Long accountId, @RequestParam Integer year) {
        return classTimetableService.listForAccount(accountId, year).stream()
                .map(TimetableMapper::toResponse)
                .toList();
    }

    @PutMapping(value = "/classes/{classId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replaceClassTimetable(@PathVariable Long classId, @RequestParam Long accountId, @RequestParam Integer year,
                                       @Valid @RequestBody List<TimetableLessonRequest> lessons) {
        classTimetableService.replaceClassTimetable(classId, accountId, year, lessons);
    }
}
