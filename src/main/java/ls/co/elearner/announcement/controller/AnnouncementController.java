package ls.co.elearner.announcement.controller;

import jakarta.validation.Valid;
import ls.co.elearner.announcement.dto.AnnouncementResponse;
import ls.co.elearner.announcement.dto.CreateAnnouncementRequest;
import ls.co.elearner.announcement.dto.UpdateAnnouncementRequest;
import ls.co.elearner.announcement.service.AnnouncementService;
import ls.co.elearner.auth.security.AuthContext;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers/{profileId}/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public List<AnnouncementResponse> list(@PathVariable Long profileId, @RequestParam Long groupId) {
        return announcementService.listForClass(profileId, AuthContext.get(), groupId);
    }

    @GetMapping("/recent")
    public List<AnnouncementResponse> recent(@PathVariable Long profileId,
                                             @RequestParam(defaultValue = "7") int days) {
        return announcementService.listRecent(profileId, AuthContext.get(), days);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementResponse create(@PathVariable Long profileId,
                                       @Valid @RequestBody CreateAnnouncementRequest request) {
        return announcementService.create(profileId, AuthContext.get(), request);
    }

    @PutMapping("/{announcementId}")
    public AnnouncementResponse update(@PathVariable Long profileId,
                                       @PathVariable Long announcementId,
                                       @RequestBody UpdateAnnouncementRequest request) {
        return announcementService.update(profileId, announcementId, request);
    }

    @DeleteMapping("/{announcementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long profileId, @PathVariable Long announcementId) {
        announcementService.delete(profileId, announcementId);
    }
}
