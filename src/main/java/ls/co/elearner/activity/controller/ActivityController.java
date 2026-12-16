package ls.co.elearner.activity.controller;

import ls.co.elearner.activity.dto.ActivityResponse;
import ls.co.elearner.activity.service.ActivityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public List<ActivityResponse> getRecent(@RequestParam Long accountId,
                                            @RequestParam(defaultValue = "5") int limit) {
        return activityService.getRecent(accountId, limit);
    }
}
