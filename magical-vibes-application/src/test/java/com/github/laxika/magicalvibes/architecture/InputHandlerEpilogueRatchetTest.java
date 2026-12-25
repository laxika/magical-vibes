package com.github.laxika.magicalvibes.architecture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * An answer to a player's choice ends through {@code InputCompletionService}, which resumes the resolution parked in
 * {@code GameData.pendingEffectResolutionEntry}, checks state-based actions once nothing of it is left, and gives
 * priority. A handler that does one of these itself can leave the parked entry behind: the spell's remaining effects
 * are dropped and {@code GameData.deferPlayerLossCheck} stays set, so no player can lose.
 *
 * <p>The scan covers the packages that answer player input, the effect handlers, which complete the answers to the
 * prompts they begin, and the dispatchers that live elsewhere ({@link #EXTRA_FILES}).
 */
class InputHandlerEpilogueRatchetTest {

    private static final String SERVICES =
            "magical-vibes-engine/src/main/java/com/github/laxika/magicalvibes/service";

    /** Package trees whose files answer player input. */
    private static final List<String> SCANNED_PKGS = List.of(
            SERVICES + "/input", SERVICES + "/interaction", SERVICES + "/effect");

    /**
     * Input-answer dispatchers outside the scanned packages. Add a file here when it grows a
     * {@code handle...Choice}/{@code applyPick}-style entry point reached from player input.
     */
    private static final List<String> EXTRA_FILES = List.of(SERVICES + "/PermanentAuctionService.java");

    /** The ending itself, which alone does what the other files may not. */
    private static final String ENDING = "InputCompletionService.java";

    /** The file that defines {@code resolveEffectsFrom} and resolves entries with it. */
    private static final String RESOLUTION_OWNER = "EffectResolutionService.java";

    /**
     * The files that check state-based actions themselves: the two attack declarations, no part of a resolution, before
     * combat goes on, and the resolution loop, which checks them for a nested resolution.
     */
    private static final Set<String> CHECK_STATE_BASED_ACTIONS = Set.of("CombatMultiChoiceContinuation.java",
            "AttackerDeclarationInteractionHandler.java", RESOLUTION_OWNER);

    @Test
    @DisplayName("No file that answers player input gives priority itself")
    void noHandlerGivesPriorityItself() throws IOException {
        assertNoCalls("resolveAutoPass", answeringFiles(), Set.of(ENDING));
    }

    @Test
    @DisplayName("No file that answers player input checks state-based actions itself")
    void noHandlerChecksStateBasedActionsItself() throws IOException {
        List<Path> files = answeringFiles();
        assertNoCalls("performStateBasedActions", files,
                Stream.concat(Stream.of(ENDING), CHECK_STATE_BASED_ACTIONS.stream()).collect(Collectors.toSet()));
        assertThat(filesCalling("performStateBasedActions", files)).containsAll(CHECK_STATE_BASED_ACTIONS);
    }

    @Test
    @DisplayName("Only the ending resumes a parked resolution, wherever the service lives")
    void onlyTheEndingResumesAParkedResolution() throws IOException {
        assertNoCalls("resolveEffectsFrom", javaFiles(SERVICES), Set.of(ENDING, RESOLUTION_OWNER));
    }

    @Test
    @DisplayName("Files that answer player input publish state only through InputCompletionService")
    void statePublishedOnlyByTheEnding() throws IOException {
        assertNoCalls("invalidateAllPlayerViews", answeringFiles(), Set.of(ENDING));
    }

    private static void assertNoCalls(String method, List<Path> files, Set<String> exempt) throws IOException {
        List<String> callers = filesCalling(method, files).stream().filter(file -> !exempt.contains(file)).toList();
        assertThat(callers)
                .withFailMessage(() -> callers + " call " + method
                        + "; end the answer through InputCompletionService.finish instead")
                .isEmpty();
    }

    private static List<String> filesCalling(String method, List<Path> files) throws IOException {
        Pattern call = Pattern.compile("\\b" + method + "\\s*\\(");
        List<String> callers = new ArrayList<>();
        for (Path file : files) {
            if (call.matcher(Files.readString(file, StandardCharsets.UTF_8)).find()) {
                callers.add(file.getFileName().toString());
            }
        }
        return callers;
    }

    private static List<Path> answeringFiles() throws IOException {
        List<Path> paths = new ArrayList<>();
        for (String pkg : SCANNED_PKGS) {
            paths.addAll(javaFiles(pkg));
        }
        for (String extra : EXTRA_FILES) {
            Path file = locateRepoRoot().resolve(extra);
            assertThat(file).isRegularFile();
            paths.add(file);
        }
        return paths;
    }

    private static List<Path> javaFiles(String directory) throws IOException {
        Path dir = locateRepoRoot().resolve(directory);
        assertThat(dir).isDirectory();
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(file -> file.toString().endsWith(".java")).sorted().toList();
        }
    }

    /** Walk up from the test working directory until a Gradle settings file is found. */
    private static Path locateRepoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            if (Files.exists(p.resolve("settings.gradle.kts")) || Files.exists(p.resolve("settings.gradle"))) {
                return p;
            }
        }
        throw new IllegalStateException(
                "Could not locate repo root (no settings.gradle[.kts]) walking up from " + dir);
    }
}
