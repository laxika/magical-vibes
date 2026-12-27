package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.ai.AiDecisionEngine;
import com.github.laxika.magicalvibes.application.MagicalVibesApplication;
import com.github.laxika.magicalvibes.carddata.CardRegistry;
import com.github.laxika.magicalvibes.cards.CardSet;
import com.github.laxika.magicalvibes.handler.GameMessageHandler;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.networking.SessionManager;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.websocket.WebSocketSessionManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.attribute.CodeAttribute;
import java.net.URISyntaxException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Holds every method to the 8,000 bytes of bytecode up to which HotSpot compiles one ({@code DontCompileHugeMethods}).
 * A longer method is interpreted for as long as the server runs, some ten times slower, and nothing else tells: a switch
 * over a sealed hierarchy grows past the limit by one more case. A static initializer runs once and may be longer.
 */
class CompilableMethodsArchTest {

    private static final int LIMIT = 8_000;

    /** The methods over the limit, and why each may be. */
    private static final Map<String, String> ALLOWED = Map.of(
            "ConditionEvaluationService.isMetByType",
            "its bare cases alone come to the limit: it needs a switch for each kind of condition",
            "PredicateEvaluationService.matchesPermanentPredicate",
            "its bare cases alone come near the limit: it needs a switch for each kind of predicate",
            "LibraryChoiceHandlerService.handleLibraryCardChosen",
            "runs once for a card a player chose from a library, never in a loop");

    /** A class of every module read. A module that isn't built can't be named here, so none is skipped unnoticed. */
    private static final Map<String, Class<?>> MODULES = Map.of(
            "magical-vibes-domain", Card.class,
            "magical-vibes-networking", SessionManager.class,
            "magical-vibes-engine", GameService.class,
            "magical-vibes-ai", AiDecisionEngine.class,
            "magical-vibes-card-data", CardRegistry.class,
            "magical-vibes-card:core", CardSet.class,
            "magical-vibes-websocket", WebSocketSessionManager.class,
            "magical-vibes-webservice", GameMessageHandler.class,
            "magical-vibes-application", MagicalVibesApplication.class);

    /** The modules not read: what holds only cards, whose constructors are all the code they have, or no game code. */
    private static final Set<String> NOT_READ = Set.of("magical-vibes-card", "magical-vibes-card:shared",
            "magical-vibes-card-test", "magical-vibes-frontend", "magical-vibes-review-server");

    private static final Pattern INCLUDED_MODULE = Pattern.compile("(?m)^include\\(\"([^\"]+)\"\\)");

    @Test
    @DisplayName("No method is longer than HotSpot compiles, but for those named here")
    void everyMethodIsCompiled() {
        Map<String, Integer> tooLong = methodsOverTheLimit();
        tooLong.keySet().removeAll(ALLOWED.keySet());

        assertThat(tooLong)
                .withFailMessage(() -> "HotSpot never compiles a method of more than " + LIMIT + " bytes of bytecode, it "
                        + "stays interpreted. Move the longest bodies of its cases into methods of their own (javap -c "
                        + "shows their length); a switch whose bare cases fill the limit is split by the kind of type "
                        + "it switches over. Found, with their bytes: " + tooLong)
                .isEmpty();
    }

    @Test
    @DisplayName("Every method named here as longer than HotSpot compiles still is")
    void noExceptionIsStale() {
        Set<String> stale = new TreeSet<>(ALLOWED.keySet());
        stale.removeAll(methodsOverTheLimit().keySet());

        assertThat(stale)
                .withFailMessage(() -> "Shorter now, renamed or gone: take it out of ALLOWED: " + stale)
                .isEmpty();
    }

    @Test
    @DisplayName("Every module of the build is read, or named here as one that isn't")
    void everyModuleIsRead() throws IOException {
        Set<String> modules = new TreeSet<>();
        Matcher included = INCLUDED_MODULE.matcher(Files.readString(repoRoot().resolve("settings.gradle.kts")));
        while (included.find()) {
            modules.add(included.group(1));
        }
        Set<String> known = new TreeSet<>(MODULES.keySet());
        known.addAll(NOT_READ);

        assertThat(modules).isEqualTo(known);
    }

    private static Map<String, Integer> methodsOverTheLimit() {
        Map<String, Integer> found = new TreeMap<>();
        MODULES.forEach((module, type) -> {
            try {
                Path location = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
                if (Files.isDirectory(location)) {
                    readClasses(location, found);
                } else {
                    try (FileSystem jar = FileSystems.newFileSystem(location)) {
                        readClasses(jar.getPath("/"), found);
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Can't read the classes of " + module, e);
            } catch (URISyntaxException e) {
                throw new IllegalStateException("Can't read the classes of " + module, e);
            }
        });
        return found;
    }

    private static void readClasses(Path root, Map<String, Integer> found) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(path -> path.toString().endsWith(".class"))::iterator) {
                ClassModel type = ClassFile.of().parse(Files.readAllBytes(file));
                for (MethodModel method : type.methods()) {
                    int length = method.findAttribute(Attributes.code()).map(CodeAttribute::codeLength).orElse(0);
                    if (length > LIMIT && !method.methodName().equalsString("<clinit>")) {
                        String owner = type.thisClass().asInternalName();
                        found.merge(owner.substring(owner.lastIndexOf('/') + 1) + "." + method.methodName().stringValue(),
                                length, Math::max);
                    }
                }
            }
        }
    }

    private static Path repoRoot() {
        Path directory = Path.of("").toAbsolutePath();
        while (!Files.exists(directory.resolve("settings.gradle.kts"))) {
            directory = directory.getParent();
        }
        return directory;
    }
}
