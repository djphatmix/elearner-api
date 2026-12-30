package ls.co.elearner.auth.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.allowed-origins:http://localhost:5173}")
    private List<String> allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(
                        (request, response, authException) -> response.setStatus(HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Any authenticated role may read an account; the controller restricts non-super-admins to their own.
                        // Listing/creating/updating accounts remain platform-level, super-admin-only actions.
                        .requestMatchers(HttpMethod.GET, "/api/accounts/*").authenticated()
                        // An admin may create profiles for their own school (checked in the controller).
                        .requestMatchers(HttpMethod.POST, "/api/profiles").hasAnyRole("SUPER_ADMIN", "ADMIN")
                        // Admins may list, view and edit profiles in their own school (checked in the controller).
                        .requestMatchers(HttpMethod.GET, "/api/profiles", "/api/profiles/all", "/api/profiles/*")
                                .hasAnyRole("SUPER_ADMIN", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/profiles/*", "/api/profiles/*/status", "/api/profiles/*/role")
                                .hasAnyRole("SUPER_ADMIN", "ADMIN")
                        // School admins may update their own school account (ownership checked in the controller).
                        .requestMatchers(HttpMethod.PUT, "/api/accounts/*").hasAnyRole("SUPER_ADMIN", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/profiles/*/temporary-password").hasAnyRole("SUPER_ADMIN", "ADMIN")
                        .requestMatchers("/api/accounts/**", "/api/profiles/**").hasRole("SUPER_ADMIN")
                        // Learners take their own published quizzes.
                        .requestMatchers("/api/learners/*/quizzes/**", "/api/learners/*/quiz-attempts/**").authenticated()
                        // Learners generate and take their own practice quizzes; the service checks ownership.
                        .requestMatchers("/api/learners/*/practise-quizzes/**").authenticated()
                        // Learners read their own timetable; the controller resolves the caller's own profile.
                        .requestMatchers(HttpMethod.GET, "/api/learners/*/timetable").authenticated()
                        // Learners read their own captured marks; the service limits them to their own profile.
                        .requestMatchers(HttpMethod.GET, "/api/learners/*/assessments").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/learners/*/dashboard").authenticated()
                        // Learners read their own learner record; the controller limits them to their own profile.
                        .requestMatchers(HttpMethod.GET, "/api/learners/profile/*").authenticated()
                        // Teachers record attendance for their own lessons (ownership checked in the service).
                        .requestMatchers("/api/teachers/*/attendance/**").hasAnyRole("ADMIN", "TEACHER")
                        // Teachers manage assessments for classes and subjects they teach (checked in the service).
                        .requestMatchers("/api/teachers/*/assessments/**").hasAnyRole("ADMIN", "TEACHER")
                        // Notices are sent by teachers and admins; audience rules are checked in the service.
                        .requestMatchers(HttpMethod.POST, "/api/notifications/notices").hasAnyRole("ADMIN", "SUPER_ADMIN", "TEACHER")
                        .requestMatchers(HttpMethod.PUT, "/api/notifications/notices/*").hasAnyRole("ADMIN", "SUPER_ADMIN", "TEACHER")
                        .requestMatchers(HttpMethod.DELETE, "/api/notifications/notices/*").hasAnyRole("ADMIN", "SUPER_ADMIN", "TEACHER")
                        // Notifications are per-recipient; each user only sees their own (checked in the service).
                        .requestMatchers("/api/notifications/**").authenticated()
                        // Teachers manage class notes for classes they teach (checked in the service).
                        .requestMatchers("/api/teachers/*/notes/**").hasAnyRole("ADMIN", "TEACHER")
                        // Teachers post and read announcements for classes they teach (checked in the service).
                        .requestMatchers("/api/teachers/*/announcements/**").hasAnyRole("ADMIN", "TEACHER")
                        // Quiz Setup: teachers manage quizzes for grades/subjects they teach (checked in the service).
                        .requestMatchers("/api/teachers/*/quiz-scopes", "/api/teachers/*/quiz-topics", "/api/teachers/*/quizzes/**")
                                .hasAnyRole("ADMIN", "TEACHER")
                        // Teachers can look up school data (learners, teachers, grades, events, periods, terms,
                        // and the learner sub-resources nested under /api/learners/**) but only admins can change it.
                        .requestMatchers(HttpMethod.GET,
                                "/api/learners/**", "/api/teachers/**", "/api/grades/**",
                                "/api/events/**", "/api/periods/**", "/api/terms/**")
                                .hasAnyRole("ADMIN", "TEACHER")
                        // Teachers write academic feedback; the service limits them to learners in their own classes.
                        .requestMatchers(HttpMethod.POST, "/api/learners/*/feedback")
                                .hasAnyRole("ADMIN", "TEACHER")
                        // Teachers save AI-assisted academic reports; the service limits them to their own classes.
                        .requestMatchers(HttpMethod.POST, "/api/learners/*/reports")
                                .hasAnyRole("ADMIN", "TEACHER")
                        // Teachers may flag learners in their own classes; the service limits them to those learners.
                        .requestMatchers(HttpMethod.PUT, "/api/learners/*")
                                .hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers(HttpMethod.PUT, "/api/feedback/**")
                                .hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers(HttpMethod.DELETE, "/api/feedback/**")
                                .hasAnyRole("ADMIN", "TEACHER")
                        .requestMatchers(
                                "/api/learners/**", "/api/teachers/**", "/api/grades/**",
                                "/api/events/**", "/api/periods/**", "/api/terms/**")
                                .hasRole("ADMIN")
                        // Only admins (for their own school, checked in the controller) can change subject weighting.
                        .requestMatchers(HttpMethod.PUT, "/api/subjects/*/weighting")
                                .hasAnyRole("SUPER_ADMIN", "ADMIN")
                        // Notes are a teacher workflow, also usable by admins.
                        .requestMatchers("/api/notes/**").hasAnyRole("ADMIN", "TEACHER")
                        // Parents read their own children; only admins link or unlink them.
                        .requestMatchers(HttpMethod.GET, "/api/parents/*/children").hasAnyRole("ADMIN", "PARENT")
                        .requestMatchers("/api/parents/**").hasRole("ADMIN")
                        // Admin approval queue; each request is checked against the admin's own school in the service.
                        .requestMatchers("/api/requests/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
