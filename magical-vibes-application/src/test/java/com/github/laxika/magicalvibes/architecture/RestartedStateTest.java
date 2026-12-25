package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Survives;
import com.github.laxika.magicalvibes.model.Survives.Restart;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks what a restarted turn ({@code RestartTurnEffect}) and a restarted game (CR 728.1) leave of the state before it,
 * field by field: nothing but the fields that say they {@link Survives survive} it. A forgotten one would silently carry
 * the old game into the new one.
 */
class RestartedStateTest {

    private static final UUID GAME_ID = UUID.randomUUID();
    private static final UUID CREATOR_ID = UUID.randomUUID();
    /** Its keys are the queued interactions, so it can't be tried alone. */
    private static final String KEYED_BY_ANOTHER_FIELD = "queuedTriggerRecords";
    /** What a copy leaves out is a cache or a callback where it is met inside a value; the game's own fields are all tried. */
    private static final SimulationCopyProbe.Exceptions INSIDE_A_FIELD = new SimulationCopyProbe.Exceptions(
            field -> field.getDeclaringClass() != GameData.class
                    && SimulationCopyCompletenessTest.EXCEPTIONS.skipped().test(field),
            SimulationCopyCompletenessTest.EXCEPTIONS.shared());

    @ParameterizedTest
    @EnumSource(Restart.class)
    @DisplayName("Every field that doesn't say it survives a restart has the value it had before anything happened")
    void unmarkedFieldsStartAnew(Restart restart) throws ReflectiveOperationException {
        List<String> kept = new ArrayList<>();
        for (Field field : fields().filter(field -> !survives(field, restart)).toList()) {
            for (int variant = 0; variant < 2; variant++) {
                String difference = SimulationCopyProbe.fieldDifference(
                        field, restarted(field, variant, restart), newGame(), INSIDE_A_FIELD);
                if (difference != null) {
                    kept.add(difference);
                    break;
                }
            }
        }

        assertThat(kept).as("GameData fields that keep something of what was before the restart").isEmpty();
    }

    @ParameterizedTest
    @EnumSource(Restart.class)
    @DisplayName("Every field that says it survives a restart keeps its value")
    void markedFieldsAreKept(Restart restart) throws ReflectiveOperationException {
        List<String> lost = new ArrayList<>();
        for (Field field : fields().filter(field -> survives(field, restart)).toList()) {
            for (int variant = 0; variant < 2; variant++) {
                GameData game = newGame();
                game.captureTurnStartSnapshot();
                SimulationCopyProbe.fill(field, game, variant);
                Object before = contents(field.get(game));
                restart(game, restart);
                if (!before.equals(contents(field.get(game)))) {
                    lost.add(field.getName());
                    break;
                }
            }
        }

        assertThat(lost).as("GameData fields a restart loses though they are said to survive it").isEmpty();
    }

    private static GameData restarted(Field field, int variant, Restart restart) throws ReflectiveOperationException {
        GameData game = newGame();
        game.captureTurnStartSnapshot();
        // What the turn restarts from is a value no default has already.
        if (!field.getName().equals("turnStartSnapshot")) {
            SimulationCopyProbe.fill(field, game, variant);
        }
        restart(game, restart);
        return game;
    }

    private static void restart(GameData game, Restart restart) {
        switch (restart) {
            case TURN -> assertThat(game.restoreTurnStartSnapshot()).isTrue();
            case GAME -> game.restartGame(List.of());
        }
    }

    private static GameData newGame() {
        return new GameData(GAME_ID, "game", CREATOR_ID, "player");
    }

    private static Stream<Field> fields() {
        return Stream.of(GameData.class.getDeclaredFields())
                .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
                .filter(field -> !field.getName().equals(KEYED_BY_ANOTHER_FIELD))
                .peek(field -> field.setAccessible(true));
    }

    private static boolean survives(Field field, Restart restart) {
        Survives survives = field.getAnnotation(Survives.class);
        return survives != null && List.of(survives.value()).contains(restart);
    }

    /** What {@code value} holds now, for a collection, which a restart may change in place; {@code value} otherwise. */
    private static Object contents(Object value) {
        return switch (value) {
            case Map<?, ?> map -> Map.copyOf(map);
            case Collection<?> collection -> List.copyOf(collection);
            case null -> "nothing";
            default -> value;
        };
    }
}
