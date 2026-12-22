package com.github.laxika.magicalvibes.review;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Files;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewPersistenceTest {
    @TempDir
    Path root;

    @Test
    void migratesExistingReviewsAndAcceptsLegacyUploadRetries() throws Exception {
        var directory = root.resolve("magical-vibes-card/a/src/main/java/com/github/laxika/magicalvibes/cards/a");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve("Alpha.java"), "package example; @CardRegistration(set=\"SOS\",collectorNumber=\"1\") public class Alpha extends Card {}");
        long taskId = 1;
        long cardId = 1;
        String token = "legacy-token";
        String payload;
        // A file with the schema from before the cost migration.
        try (var database = RunDatabase.open(root.resolve("persistent-run-1.sqlite"), "classpath:review-db/changelog/001-review-schema.sql")) {
            var jdbc = database.jdbc();
            jdbc.update("INSERT INTO review_run(id,name,model,reasoning_effort,created_at) VALUES (1,'Before costs','sol','high',?)", "2026-01-01T00:00:00Z");
            jdbc.update("INSERT INTO review_card(id,class_name,display_name) VALUES (1,'example.Alpha','Alpha')");
            jdbc.update("INSERT INTO review_task(id,run_id,card_id,class_name,source_path,set_code,collector_number) VALUES (1,1,1,'example.Alpha',?,'SOS','1')", directory.resolve("Alpha.java").toString());
            jdbc.update("INSERT INTO review_attempt(token,task_id,worker_id,started_at) VALUES (?,1,'legacy-worker',?)", token, "2026-01-01T00:00:30Z");
            jdbc.update("UPDATE review_task SET current_attempt=? WHERE id=1", token);
            payload = """
                    {"attemptToken":"%s","outcome":"FINDINGS","cardName":"Alpha","findings":["Missing trigger."],
                     "reviewedCommit":"%s","publicationStatus":"NOT_REQUIRED","publishedCommit":null,
                     "executionError":null,"publicationError":null}
                    """.formatted(token, "a".repeat(40));
            jdbc.update("UPDATE review_attempt SET outcome='FINDINGS',publication_status='NOT_REQUIRED',finished_at=?,result_json=? WHERE token=?", "2026-01-01T00:01:00Z", payload, token);
            jdbc.update("INSERT INTO review_finding(attempt_token,description) VALUES (?,?)", token, "Missing trigger.");
            jdbc.update("UPDATE review_task SET status='COMPLETED' WHERE id=?", taskId);
        }
        try (var context = start()) {
            var service = context.getBean(ReviewService.class);
            assertThat(service.task(taskId)).containsEntry("estimatedCostUsd", null).containsEntry("inputTokens", null)
                    .containsEntry("outcome", "FINDINGS");
            assertThat((List<?>) service.card(cardId).get("reviews")).hasSize(1);
            assertThat(service.run(1)).containsEntry("estimatedCostUsd", null).containsEntry("missingCostCount", 1);
            var legacy = context.getBean(ObjectMapper.class).readValue(payload, ReviewService.Result.class);
            service.submit(taskId, legacy);
            assertThat(service.run(1)).containsEntry("findingCount", 1).containsEntry("active", 0);

            var next = service.createRun(new ReviewService.NewRun("Next", "opus", "low"));
            assertThat(next).containsEntry("id", 2).containsEntry("active", 0);
            assertThat(root.resolve("persistent-run-2.sqlite")).exists();
            service.activate(2L);
            assertThat(((Number) service.claim(new ReviewService.Claim("worker")).get("id")).longValue()).isEqualTo(2);
        }
        byte[] original = Files.readAllBytes(root.resolve("persistent-run-1.sqlite"));
        try (var context = start()) {
            var service = context.getBean(ReviewService.class);
            assertThat(service.runs()).extracting(run -> run.get("active")).containsExactly(1, 0);
            assertThat((List<?>) service.card(cardId).get("reviews")).hasSize(2);
        }
        assertThat(Files.readAllBytes(root.resolve("persistent-run-1.sqlite"))).isEqualTo(original);
    }

    @Test
    @DisplayName("A pause survives a restart, and an empty file from an interrupted creation is reused")
    void restartsKeepThePauseAndReuseEmptyFiles() throws Exception {
        var directory = root.resolve("magical-vibes-card/a/src/main/java/com/github/laxika/magicalvibes/cards/a");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve("Alpha.java"), "package example; @CardRegistration(set=\"SOS\",collectorNumber=\"1\") public class Alpha extends Card {}");
        RunDatabase.open(root.resolve("persistent-run-1.sqlite"), RunDatabase.CHANGELOG).close();
        try (var context = start()) {
            var service = context.getBean(ReviewService.class);
            assertThat(service.runs()).isEmpty();
            assertThat(service.createRun(new ReviewService.NewRun("First", "opus", "low"))).containsEntry("id", 1).containsEntry("active", 1);
            service.activate(null);
        }
        try (var context = start()) {
            var service = context.getBean(ReviewService.class);
            assertThat(service.runs()).hasSize(1);
            assertThat(service.claim(new ReviewService.Claim("worker"))).isNull();
        }
    }

    @Test
    void restartsKeepResultsActiveRunAndUnfinishedClaimsWithoutReassignment() throws Exception {
        var directory = root.resolve("magical-vibes-card/a/src/main/java/com/github/laxika/magicalvibes/cards/a");
        Files.createDirectories(directory);
        for (String name : List.of("Alpha", "Beta")) {
            Files.writeString(directory.resolve(name + ".java"), "package example; @CardRegistration(set=\"SOS\",collectorNumber=\"1\") public class " + name + " extends Card {}");
        }
        long runId;
        long taskId;
        try (var context = start()) {
            var service = context.getBean(ReviewService.class);
            runId = ((Number) service.createRun(new ReviewService.NewRun("Persistent", "sol", "high")).get("id")).longValue();
            var task = service.claim(new ReviewService.Claim("finished-worker"));
            taskId = ((Number) task.get("id")).longValue();
            service.submit(taskId, new ReviewService.Result((String) task.get("attemptToken"), "FINDINGS", "Alpha", List.of("Missing trigger."), "b".repeat(40), "NOT_REQUIRED", null, null, null, 1000L, 800L, 200L, new BigDecimal("0.004")));
            service.claim(new ReviewService.Claim("disconnected-worker"));
        }
        try (var context = start()) {
            var service = context.getBean(ReviewService.class);
            assertThat(service.run(runId)).containsEntry("active", 1).containsEntry("completed", 1)
                    .containsEntry("running", 1).containsEntry("findingCount", 1);
            assertThat(service.claim(new ReviewService.Claim("replacement"))).isNull();
            assertThat(context.getBean(ReviewDatabases.class).withRun(runId).jdbc().queryForObject("SELECT COUNT(*) FROM DATABASECHANGELOG", Integer.class)).isEqualTo(2);
            assertThat(((Number) service.task(taskId).get("estimatedCostUsd")).doubleValue()).isEqualTo(0.004);
            assertThat(((Number) service.task(taskId).get("inputTokens")).longValue()).isEqualTo(1000);
            service.requeueRun(runId, "RUNNING");
            assertThat(service.claim(new ReviewService.Claim("replacement"))).isNotNull();
        }
    }

    private ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(ReviewServerApplication.class).run("--server.port=0",
                "--review.repository-root=" + root, "--review.database-path=" + root.resolve("persistent.sqlite"));
    }
}
