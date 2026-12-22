package com.github.laxika.magicalvibes.review;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;

/** Finds the checkout whose cards are reviewed. */
@Configuration
public class ReviewConfiguration {
    @Bean
    Path reviewRepositoryRoot(@Value("${review.repository-root:}") String configured) {
        Path candidate = Path.of(configured.isBlank() ? System.getProperty("user.dir") : configured)
                .toAbsolutePath().normalize();
        if (!configured.isBlank()) {
            return candidate;
        }
        while (candidate != null && !Files.exists(candidate.resolve("settings.gradle.kts"))) {
            candidate = candidate.getParent();
        }
        if (candidate == null) {
            throw new IllegalStateException("Set REVIEW_REPOSITORY_ROOT to a magical-vibes checkout");
        }
        return candidate;
    }
}
