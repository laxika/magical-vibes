package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.CardScanner;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.layer.Layer;
import com.github.laxika.magicalvibes.service.effect.LayerClassifier;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Whether the shortcut of the CR 613.8 dependency trials ever misses a dependency, over random boards of the pool's
 * cards with layered static abilities. In a test JVM ({@code -DverifyLayerDependencyPruning=true}) every layered pass
 * also runs the trials the shortcut skipped, all of them on boards of this size, and throws when one finds a
 * dependency. The relation alone decides the
 * order of a layer's effects, and the order decides the result, so a pass that doesn't throw got both right.
 */
class LayerDependencyPruningTest {

    /** Sets with many kinds of layered effects: levelers, granted static abilities, changelings, animated permanents. */
    private static final Set<String> SETS =
            Set.of("ROE", "KHM", "MH1", "MH2", "TSP", "FUT", "LRW", "NEO", "ELD", "MRD", "10E", "ZNR");
    private static final int BOARDS = 600;
    private static final int PERMANENTS = 12;
    /** The layers with an ordering by dependency. */
    private static final List<Layer> LAYERS =
            List.of(Layer.L3_TEXT, Layer.L4_TYPE, Layer.L5_COLOR, Layer.L6_ABILITIES, Layer.L7B_SET_PT);
    private static final List<CounterType> COUNTERS = List.of(CounterType.LEVEL, CounterType.PLUS_ONE_PLUS_ONE,
            CounterType.FLYING, CounterType.HEXPROOF, CounterType.PRIMEVAL);

    @Test
    @DisplayName("On random boards of real cards, the skipped dependency trials would have found no dependency")
    void skippedTrialsFindNoDependency() {
        assertThat(Boolean.getBoolean("verifyLayerDependencyPruning")).isTrue();
        GameTestHarness harness = new GameTestHarness();
        GameData gameData = harness.getGameData();
        Map<Layer, List<Supplier<? extends Card>>> pool = cardsByLayer();
        assertThat(pool.keySet()).containsAll(LAYERS);

        for (int seed = 0; seed < BOARDS; seed++) {
            gameData.playerBattlefields.values().forEach(List::clear);
            gameData.floatingEffects.clear();
            Random random = new Random(seed);
            List<Permanent> board = randomBoard(harness, pool, random);
            assertThatCode(() -> harness.getGameQueryService().withQueryScope(gameData, () -> board.stream()
                    .map(permanent -> harness.getGameQueryService().computeStaticBonus(gameData, permanent)).toList()))
                    .as("board %d: %s", seed, board.stream().map(permanent -> permanent.getCard().getName()).toList())
                    .doesNotThrowAnyException();
        }
    }

    /** Half the board's cards work in one layer, so that they meet there; the others in any. */
    private static List<Permanent> randomBoard(GameTestHarness harness, Map<Layer, List<Supplier<? extends Card>>> pool,
                                               Random random) {
        GameData gameData = harness.getGameData();
        Layer shared = LAYERS.get(random.nextInt(LAYERS.size()));
        List<Permanent> board = new ArrayList<>();
        for (int i = 0; i < PERMANENTS; i++) {
            List<Supplier<? extends Card>> cards =
                    pool.get(i % 2 == 0 ? shared : LAYERS.get(random.nextInt(LAYERS.size())));
            Permanent permanent = harness.addToBattlefieldAndReturn(
                    random.nextBoolean() ? harness.getPlayer1() : harness.getPlayer2(),
                    cards.get(random.nextInt(cards.size())).get());
            permanent.setChosenColor(CardColor.values()[random.nextInt(CardColor.values().length)]);
            permanent.setChosenSubtype(random.nextBoolean() ? CardSubtype.GOBLIN : CardSubtype.ISLAND);
            if (random.nextInt(4) == 0) {
                permanent.setCounterCount(COUNTERS.get(random.nextInt(COUNTERS.size())), 1 + random.nextInt(7));
            }
            board.add(permanent);
        }
        for (Permanent permanent : board) {
            Card card = permanent.getCard();
            if (card.isAura() || card.getSubtypes().contains(CardSubtype.EQUIPMENT)) {
                Permanent holder = board.get(random.nextInt(board.size()));
                if (holder != permanent) {
                    permanent.setAttachedTo(holder.getId());
                }
            }
        }
        List<CardEffect> resolved = List.of(
                new LosesAllAbilitiesEffect(Subjects.target(), Duration.UNTIL_END_OF_TURN),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                new RemoveKeywordEffect(Keyword.HEXPROOF, Subjects.target(), Duration.UNTIL_END_OF_TURN));
        for (CardEffect effect : resolved) {
            if (random.nextInt(3) == 0) {
                gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Probe", null,
                        harness.getPlayer1().getId(), effect, board.get(random.nextInt(board.size())).getId(), null, null,
                        Duration.UNTIL_END_OF_TURN, 0));
            }
        }
        return board;
    }

    private static Map<Layer, List<Supplier<? extends Card>>> cardsByLayer() {
        Map<Layer, List<Supplier<? extends Card>>> pool = new EnumMap<>(Layer.class);
        Map<String, Supplier<? extends Card>> factories = new TreeMap<>();
        CardScanner.scan().values().stream().flatMap(Collection::stream)
                .filter(printing -> SETS.contains(printing.setCode()))
                .forEach(printing -> factories.putIfAbsent(printing.cardClassName(), printing.factory()));
        factories.values().forEach(factory -> {
            Card card = factory.get();
            if (card.getType() == null || card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)) {
                return;
            }
            for (Layer layer : LAYERS) {
                if (card.getStaticEffects().stream().anyMatch(
                        effect -> LayerClassifier.possibleLayers(effect.getClass()).contains(layer))) {
                    pool.computeIfAbsent(layer, ignored -> new ArrayList<>()).add(factory);
                }
            }
        });
        return pool;
    }
}
