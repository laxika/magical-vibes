package com.github.laxika.magicalvibes.architecture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Holds the engine and the AI to asking a legality rule for its reason ({@code Optional<GameText>}, empty when the
 * action is legal) instead of catching what it throws. A caught {@code IllegalStateException} that reads as "not legal"
 * also hides every defect that throws one. A catch that rethrows is fine, as one that restores the game is; any other
 * is named here with why the exception isn't an answer to a yes/no question.
 */
class LegalityExceptionArchTest {

    /** Each file's catches that don't rethrow: how many, and why they aren't a legality question. */
    private static final Map<String, Allowed> ALLOWED = Map.ofEntries(
            Map.entry("CastSessionService.java", new Allowed(6,
                    "a cast already begun is reversed, its caster told why (CR 734.1)")),
            Map.entry("MayCastHandlerService.java", new Allowed(1,
                    "Word of Command's play is a real command, refused like a player's own")),
            Map.entry("GraveyardArrangementService.java", new Allowed(1, "reflection on a field it may not read")),
            Map.entry("GameMessageTransport.java", new Allowed(1, "a message that can't be delivered")),
            Map.entry("GameEventDispatcher.java", new Allowed(1, "a broken observer mustn't undo a committed event")),
            Map.entry("AiGameActions.java", new Allowed(12, "the AI's command, refused by the engine and logged")),
            Map.entry("AiChoiceHandler.java", new Allowed(1, "the AI's turn goes on after a failed answer, logged")),
            Map.entry("AiDecisionScheduler.java", new Allowed(1, "the scheduler outlives a failed decision, logged")),
            Map.entry("AiDecisionEngine.java", new Allowed(4,
                    "a declaration or message of the AI's that failed, logged, with a fallback")),
            Map.entry("HardAiDecisionEngine.java", new Allowed(4, "a failed search falls back to the evaluator, logged")),
            Map.entry("MCTSEngine.java", new Allowed(3, "a failed simulation is counted and dropped")),
            Map.entry("GameSimulator.java", new Allowed(5, "a simulated command the engine refuses ends that line")));

    private static final Pattern CATCH = Pattern.compile("catch \\((?:final )?([\\w.|\\s]+?)\\s+\\w+\\) \\{");
    private static final Pattern CATCHES_REFUSAL = Pattern.compile(
            "\\b(?:IllegalStateException|GameActionException|NotEnoughManaException|RuntimeException|Exception|Throwable)\\b");
    private static final Pattern RETHROWS = Pattern.compile("\\bthrow\\b");

    private record Allowed(int catches, String reason) {
    }

    @Test
    @DisplayName("No engine or AI code answers a yes/no question by catching the exception a rule throws")
    void noCatchTurnsARefusalIntoAnAnswer() throws IOException {
        Map<String, List<String>> found = new TreeMap<>();
        for (Path source : sources()) {
            String code = Files.readString(source);
            Matcher matcher = CATCH.matcher(code);
            while (matcher.find()) {
                if (CATCHES_REFUSAL.matcher(matcher.group(1)).find()
                        && !RETHROWS.matcher(block(code, matcher.end())).find()) {
                    long line = code.substring(0, matcher.start()).lines().count();
                    found.computeIfAbsent(source.getFileName().toString(), name -> new ArrayList<>()).add("line " + line);
                }
            }
        }

        Map<String, Integer> counts = new TreeMap<>();
        found.forEach((file, lines) -> counts.put(file, lines.size()));
        Map<String, Integer> allowed = new TreeMap<>();
        ALLOWED.forEach((file, entry) -> allowed.put(file, entry.catches()));
        assertThat(counts)
                .withFailMessage(() -> "A legality question is answered by a check returning Optional<GameText>, not by "
                        + "catching an exception, which would hide defects too. Convert the catch, or name it in this "
                        + "test with a reason. Found: " + found + ", allowed: " + ALLOWED)
                .isEqualTo(allowed);
    }

    /** The code of the block that opened just before {@code start}. */
    private static String block(String code, int start) {
        int depth = 1;
        int end = start;
        while (depth > 0) {
            char c = code.charAt(end++);
            depth += c == '{' ? 1 : c == '}' ? -1 : 0;
        }
        return code.substring(start, end);
    }

    private static List<Path> sources() throws IOException {
        List<Path> sources = new ArrayList<>();
        for (String module : List.of("magical-vibes-engine", "magical-vibes-ai")) {
            try (Stream<Path> files = Files.walk(repoRoot().resolve(module).resolve("src/main/java"))) {
                files.filter(path -> path.toString().endsWith(".java")).forEach(sources::add);
            }
        }
        return sources;
    }

    private static Path repoRoot() {
        Path directory = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(directory.resolve("magical-vibes-engine"))) {
            directory = directory.getParent();
        }
        return directory;
    }
}
