package ls.co.elearner.common.config;

import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.profile.repository.ProfileRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.util.Optional;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class AuditingConfig {

    @Bean
    public AuditorAware<String> auditorProvider(ProfileRepository profileRepository) {
        return () -> Optional.ofNullable(AuthContext.get())
                .map(user -> resolveName(profileRepository, user));
    }

    private String resolveName(ProfileRepository profileRepository, AuthenticatedUser user) {
        return profileRepository.findById(user.profileId())
                .map(profile -> (profile.getFirstName() + " " + profile.getLastName()).trim())
                .filter(name -> !name.isBlank())
                .orElse(user.emailAddress());
    }
}
