package ls.co.elearner.activity.service;

import ls.co.elearner.activity.dto.ActivityResponse;

import java.util.List;

public interface ActivityService {

    List<ActivityResponse> getRecent(Long accountId, int limit);

    void record(Long accountId, String userName, String action, String subject);
}
