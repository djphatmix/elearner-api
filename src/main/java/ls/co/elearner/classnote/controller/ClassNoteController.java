package ls.co.elearner.classnote.controller;

import jakarta.validation.Valid;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.classnote.dto.ClassNoteResponse;
import ls.co.elearner.classnote.dto.CreateClassNoteRequest;
import ls.co.elearner.classnote.dto.NoteSubjectResponse;
import ls.co.elearner.classnote.dto.UpdateNoteIndexStatusRequest;
import ls.co.elearner.classnote.dto.UploadUrlRequest;
import ls.co.elearner.classnote.dto.UploadUrlResponse;
import ls.co.elearner.classnote.service.ClassNoteService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers/{profileId}/notes")
public class ClassNoteController {

    private final ClassNoteService classNoteService;

    public ClassNoteController(ClassNoteService classNoteService) {
        this.classNoteService = classNoteService;
    }

    @GetMapping
    public List<ClassNoteResponse> list(@PathVariable Long profileId, @RequestParam Long groupId) {
        return classNoteService.list(profileId, AuthContext.get(), groupId);
    }

    @GetMapping("/subjects")
    public List<NoteSubjectResponse> subjects(@PathVariable Long profileId, @RequestParam Long groupId) {
        return classNoteService.subjects(profileId, AuthContext.get(), groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClassNoteResponse create(@PathVariable Long profileId,
                                    @Valid @RequestBody CreateClassNoteRequest request) {
        return classNoteService.create(profileId, AuthContext.get(), request);
    }

    @PostMapping("/upload-url")
    public UploadUrlResponse uploadUrl(@PathVariable Long profileId,
                                       @RequestBody UploadUrlRequest request) {
        return classNoteService.uploadUrl(profileId, AuthContext.get(), request);
    }

    @PutMapping("/{noteId}")
    public ClassNoteResponse update(@PathVariable Long profileId,
                                    @PathVariable Long noteId,
                                    @Valid @RequestBody CreateClassNoteRequest request) {
        return classNoteService.update(profileId, AuthContext.get(), noteId, request);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long profileId, @PathVariable Long noteId) {
        classNoteService.delete(profileId, AuthContext.get(), noteId);
    }

    @PatchMapping("/{noteId}/index-status")
    public ClassNoteResponse updateIndexStatus(@PathVariable Long profileId,
                                               @PathVariable Long noteId,
                                               @Valid @RequestBody UpdateNoteIndexStatusRequest request) {
        return classNoteService.updateIndexStatus(profileId, AuthContext.get(), noteId, request);
    }
}
