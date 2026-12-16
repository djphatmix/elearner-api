package ls.co.elearner.activity.service;

import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import org.springframework.stereotype.Component;

@Component
public class ActivityActor {

    private static final String FALLBACK_NAME = "System";

    private final ProfileRepository profileRepository;

    public ActivityActor(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public String currentUserName() {
        AuthenticatedUser user = AuthContext.get();
        if (user == null || user.profileId() == null) {
            return FALLBACK_NAME;
        }
        return profileRepository.findById(user.profileId())
                .map(ActivityActor::fullName)
                .filter(name -> !name.isBlank())
                .orElse(FALLBACK_NAME);
    }

    private static String fullName(Profile profile) {
        String first = profile.getFirstName() == null ? "" : profile.getFirstName().trim();
        String last = profile.getLastName() == null ? "" : profile.getLastName().trim();
        return (first + " " + last).trim();
    }
}
