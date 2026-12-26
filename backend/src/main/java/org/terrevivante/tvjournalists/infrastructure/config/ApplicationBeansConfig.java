package org.terrevivante.tvjournalists.infrastructure.config;

import jakarta.validation.Validator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.terrevivante.tvjournalists.application.service.InteractionApplicationService;
import org.terrevivante.tvjournalists.application.service.InteractionReadApplicationService;
import org.terrevivante.tvjournalists.application.service.JournalistApplicationService;
import org.terrevivante.tvjournalists.infrastructure.service.TransactionalJournalistService;
import org.terrevivante.tvjournalists.application.service.JournalistReadApplicationService;
import org.terrevivante.tvjournalists.application.service.ReferenceDataApplicationService;
import org.terrevivante.tvjournalists.application.service.ThemeApplicationService;
import org.terrevivante.tvjournalists.application.service.UserApplicationService;
import org.terrevivante.tvjournalists.application.validation.ApplicationValidator;
import org.terrevivante.tvjournalists.application.port.InteractionReadRepository;
import org.terrevivante.tvjournalists.application.port.JournalistReadRepository;
import org.terrevivante.tvjournalists.domain.port.ActivityRepository;
import org.terrevivante.tvjournalists.domain.port.ApplicationUserRepository;
import org.terrevivante.tvjournalists.domain.port.InteractionLogRepository;
import org.terrevivante.tvjournalists.domain.port.JournalistRepository;
import org.terrevivante.tvjournalists.domain.port.MediaRepository;
import org.terrevivante.tvjournalists.domain.port.ThemeRepository;

@Configuration
public class ApplicationBeansConfig {

    @Bean
    public ApplicationValidator applicationValidator(Validator validator) {
        return new ApplicationValidator(validator);
    }

    @Bean
    public TransactionalJournalistService journalistApplicationService(
            JournalistRepository journalistRepository,
            InteractionLogRepository interactionLogRepository,
            MediaRepository mediaRepository,
            ThemeRepository themeRepository,
            ApplicationValidator applicationValidator) {
        JournalistApplicationService core = new JournalistApplicationService(
            journalistRepository, interactionLogRepository,
            mediaRepository, themeRepository, applicationValidator);
        return new TransactionalJournalistService(core);
    }

    @Bean
    public JournalistReadApplicationService journalistReadApplicationService(
            JournalistReadRepository journalistReadRepository) {
        return new JournalistReadApplicationService(journalistReadRepository);
    }

    @Bean
    public InteractionApplicationService interactionApplicationService(
            InteractionLogRepository interactionLogRepository,
            JournalistRepository journalistRepository,
            ActivityRepository activityRepository,
            ApplicationValidator applicationValidator) {
        return new InteractionApplicationService(
            interactionLogRepository,
            journalistRepository,
            activityRepository,
            applicationValidator
        );
    }

    @Bean
    public InteractionReadApplicationService interactionReadApplicationService(
            InteractionReadRepository interactionReadRepository,
            JournalistRepository journalistRepository) {
        return new InteractionReadApplicationService(interactionReadRepository, journalistRepository);
    }

    @Bean
    public UserApplicationService userApplicationService(
            ApplicationUserRepository applicationUserRepository,
            PasswordEncoder passwordEncoder,
            ApplicationValidator applicationValidator) {
        return new UserApplicationService(applicationUserRepository, passwordEncoder, applicationValidator);
    }

    @Bean
    public ReferenceDataApplicationService referenceDataApplicationService(MediaRepository mediaRepository) {
        return new ReferenceDataApplicationService(mediaRepository);
    }

    @Bean
    public ThemeApplicationService themeApplicationService(
            ThemeRepository themeRepository,
            ApplicationValidator applicationValidator) {
        return new ThemeApplicationService(themeRepository, applicationValidator);
    }
}
