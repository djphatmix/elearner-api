package ls.co.elearner.activity.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.repository.AccountRepository;
import ls.co.elearner.activity.dto.ActivityResponse;
import ls.co.elearner.activity.entity.Activity;
import ls.co.elearner.activity.repository.ActivityRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ActivityServiceImpl implements ActivityService {

    private static final int MAX_LIMIT = 50;

    private final ActivityRepository activityRepository;
    private final AccountRepository accountRepository;

    public ActivityServiceImpl(ActivityRepository activityRepository, AccountRepository accountRepository) {
        this.activityRepository = activityRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityResponse> getRecent(Long accountId, int limit) {
        int size = Math.min(Math.max(limit, 1), MAX_LIMIT);
        return activityRepository.findByAccountIdOrderByOccurredAtDesc(accountId, PageRequest.of(0, size))
                .stream()
                .map(a -> new ActivityResponse(a.getId(), a.getUserName(), a.getAction(), a.getSubject(), a.getOccurredAt()))
                .toList();
    }

    @Override
    public void record(Long accountId, String userName, String action, String subject) {
        Account account = accountRepository.getReferenceById(accountId);
        Activity activity = new Activity();
        activity.setAccount(account);
        activity.setUserName(userName);
        activity.setAction(action);
        activity.setSubject(subject);
        activity.setOccurredAt(Instant.now());
        activityRepository.save(activity);
    }
}
