package ls.co.elearner.auth.security;

import ls.co.elearner.profile.repository.ProfileRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileUserDetailsService implements UserDetailsService {

    private final ProfileRepository profileRepository;

    public ProfileUserDetailsService(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String emailAddress) {
        return profileRepository.findByEmailAddressIgnoreCase(emailAddress)
                .map(ProfileUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("No profile for " + emailAddress));
    }
}
