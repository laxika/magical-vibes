package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.InCopies;
import com.github.laxika.magicalvibes.model.InCopies.Treatment;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StateCopier;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ScanResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Checks that a copy of the game ({@link GameData#simulationCopy()}) carries every field of the game, its permanents and
 * its stack entries, with a value of its own for what can change. A field that is lost vanishes from every simulation,
 * silently, and the AI plans against a game that differs from the real one; a mutable value shared with the copy lets an
 * imagined move change the real game.
 *
 * <p>{@link SimulationCopyProbe} fills and compares the fields by their types, so a new field is checked as it is. One
 * that a copy leaves out or shares says so, with the reason, in its {@link InCopies}.
 */
class SimulationCopyCompletenessTest {

    private static final String MODEL = GameData.class.getPackageName();
    private static final Set<String> DEFINITIONS =
            Set.of("effect", "filter", "condition", "amount", "text", "trigger");

    /** What names state though it stands among the definitions, each with why no game ever holds one. */
    private static final Map<Class<?>, String> NEVER_HELD = Map.of(
            FilterContext.class, "What one question to a predicate is asked about, made for that question.");

    /** Left out, but filled by the copy itself, so it is tried like a copied one. */
    private static final String FILLED_BY_THE_COPY = "playerBattlefields";
    /** Its keys are the queued interactions, so it can't be tried alone ({@code GameDataDeepCopyTest}). */
    private static final String KEYED_BY_ANOTHER_FIELD = "queuedTriggerRecords";

    /** What a copy of the game may treat differently from the original. */
    static final SimulationCopyProbe.Exceptions EXCEPTIONS = new SimulationCopyProbe.Exceptions(
            field -> is(field, Treatment.LEFT_OUT) && !field.getName().equals(FILLED_BY_THE_COPY)
                    || field.getName().equals(KEYED_BY_ANOTHER_FIELD),
            field -> is(field, Treatment.SHARED) || is(field, Treatment.ELEMENTS_SHARED));

    @Test
    @DisplayName("Every type a game can hold says what a copy of the game does with it")
    void everyTypeSaysHowItIsCopied() {
        assertThatCode(StateCopier::prepare).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Copies share effects, predicates, conditions and amounts, so one that holds state says so")
    void sharedDefinitionsHoldNoState() {
        List<String> hidingState = new ArrayList<>();
        for (Class<?> type : modelTypes()) {
            if (!isDefinition(type) || NEVER_HELD.containsKey(type)) {
                continue;
            }
            if (said(type) == null) {
                Stream.of(type.getDeclaredFields())
                        .filter(field -> !Modifier.isStatic(field.getModifiers()) && holdsState(field.getGenericType()))
                        .map(field -> type.getSimpleName() + "." + field.getName())
                        .forEach(hidingState::add);
            } else {
                StateCopier.prepare(type);
            }
        }

        assertThat(hidingState)
                .as("A copy of the game would share this state with the original: annotate the class with @InCopies")
                .isEmpty();
    }

    @Test
    @DisplayName("What a copy shares or leaves out is given a reason")
    void exceptionsHaveReasons() {
        List<String> unexplained = new ArrayList<>();
        for (Class<?> type : modelTypes()) {
            if (isUnexplained(type.getDeclaredAnnotation(InCopies.class))) {
                unexplained.add(type.getSimpleName());
            }
            Stream.of(type.getDeclaredFields())
                    .filter(field -> isUnexplained(field.getDeclaredAnnotation(InCopies.class)))
                    .forEach(field -> unexplained.add(type.getSimpleName() + "." + field.getName()));
        }

        assertThat(unexplained).isEmpty();
    }

    @Test
    @DisplayName("simulationCopy() gives the copy its own value of every GameData field")
    void simulationCopyCoversEveryField() {
        assertThat(SimulationCopyProbe.uncopiedFields(GameData.class,
                () -> new GameData(UUID.randomUUID(), "game", UUID.randomUUID(), "player"),
                GameData::simulationCopy, EXCEPTIONS))
                .as("GameData fields an AI simulation copy loses or shares with the real game")
                .isEmpty();
    }

    @Test
    @DisplayName("A copy of a stack entry has its own value of every StackEntry field")
    void stackEntryCopyCoversEveryField() {
        assertThat(SimulationCopyProbe.uncopiedFields(StackEntry.class,
                () -> new StackEntry(new Card(), UUID.randomUUID()), StackEntry::new, EXCEPTIONS))
                .as("StackEntry fields a copy loses or shares with the original")
                .isEmpty();
    }

    @Test
    @DisplayName("A copy of a permanent has its own value of every Permanent field")
    void permanentCopyCoversEveryField() {
        assertThat(SimulationCopyProbe.uncopiedFields(Permanent.class,
                () -> new Permanent(new Card()), Permanent::new, EXCEPTIONS))
                .as("Permanent fields a copy loses or shares with the original")
                .isEmpty();
    }

    /** Every class of the model, and every effect wherever it is. */
    private static List<Class<?>> modelTypes() {
        try (ScanResult scan = new ClassGraph().enableClassInfo().ignoreClassVisibility()
                .acceptPackages("com.github.laxika.magicalvibes").scan()) {
            return Stream.concat(
                            scan.getAllClasses().stream().filter(type -> type.getPackageName().startsWith(MODEL)),
                            scan.getClassesImplementing(CardEffect.class).stream())
                    .filter(type -> type.getResource() == null || !type.getClasspathElementURI().toString().contains("test"))
                    .map(ClassInfo::getName).distinct().<Class<?>>map(SimulationCopyCompletenessTest::load).toList();
        }
    }

    private static Class<?> load(String name) {
        try {
            return Class.forName(name, false, SimulationCopyCompletenessTest.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean isDefinition(Class<?> type) {
        String home = type.getPackageName();
        return CardEffect.class.isAssignableFrom(type)
                || home.startsWith(MODEL + ".") && DEFINITIONS.contains(home.substring(MODEL.length() + 1));
    }

    /** Whether a value of {@code type} can hold a permanent, a stack entry or another object that copies have their own of. */
    private static boolean holdsState(Type type) {
        return switch (type) {
            case Class<?> plain when plain.isRecord() && !isDefinition(plain) && said(plain) == null ->
                    Stream.of(plain.getDeclaredFields()).filter(field -> !Modifier.isStatic(field.getModifiers()))
                            .map(Field::getGenericType).filter(held -> held != plain)
                            .anyMatch(SimulationCopyCompletenessTest::holdsState);
            case Class<?> plain when plain.isArray() -> holdsState(plain.getComponentType());
            case Class<?> plain -> said(plain) != null && said(plain).value() == Treatment.COPIED;
            // A function reads the state it is given and holds none.
            case ParameterizedType generic -> !((Class<?>) generic.getRawType()).getPackageName()
                    .equals("java.util.function")
                    && (holdsState(generic.getRawType()) || Arrays.stream(generic.getActualTypeArguments())
                    .anyMatch(SimulationCopyCompletenessTest::holdsState));
            case WildcardType wildcard -> holdsState(wildcard.getUpperBounds()[0]);
            case GenericArrayType array -> holdsState(array.getGenericComponentType());
            default -> false;
        };
    }

    private static InCopies said(Class<?> type) {
        for (Class<?> declaring = type; declaring != null; declaring = declaring.getSuperclass()) {
            InCopies said = declaring.getDeclaredAnnotation(InCopies.class);
            if (said != null) {
                return said;
            }
        }
        return null;
    }

    private static boolean is(Field field, Treatment treatment) {
        InCopies said = field.getDeclaredAnnotation(InCopies.class);
        return said != null && said.value() == treatment;
    }

    private static boolean isUnexplained(InCopies said) {
        return said != null && said.value() != Treatment.COPIED && said.why().isBlank();
    }
}
