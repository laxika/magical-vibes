package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GoblinSpy;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.combat.block.CombatBlockService;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** What {@link Determinizer} shuffles for the AI, player one, and what it leaves because the AI can see it. */
@Tag("scryfall")
@DisplayName("A determinization keeps what the AI can see and shuffles what it can't")
class DeterminizerTest {

    private static final int SAMPLES = 40;

    private GameTestHarness harness;
    private Player ai;
    private Player opponent;
    private GameData gd;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        ai = harness.getPlayer1();
        opponent = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setLibrary(ai, cards(10));
        harness.setLibrary(opponent, cards(10));
        harness.setHand(opponent, List.of(new GrizzlyBears(), new GrizzlyBears()));
    }

    private static List<Card> cards(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new Forest());
        }
        return cards;
    }

    private List<GameData> samples() {
        Set<UUID> visible = HeadlessSimulationContext.getSimulator().visibleLibraryTops(gd, ai.getId());
        Determinizer determinizer = new Determinizer(HeadlessSimulationContext.getSimulator()::copyOf);
        Random rng = new Random(7);
        return Stream.generate(() -> determinizer.determinize(gd, ai.getId(), visible, rng)).limit(SAMPLES).toList();
    }

    private static Set<UUID> tops(List<GameData> samples, Player player) {
        Set<UUID> tops = new HashSet<>();
        samples.forEach(sample -> tops.add(sample.playerDecks.get(player.getId()).getFirst().getId()));
        return tops;
    }

    private static List<UUID> ids(List<Card> cards) {
        return cards.stream().map(Card::getId).toList();
    }

    @Test
    @DisplayName("Neither library's top card is known without an effect that shows it")
    void shufflesHiddenTops() {
        List<GameData> samples = samples();

        assertThat(tops(samples, ai)).hasSizeGreaterThan(1);
        assertThat(tops(samples, opponent)).hasSizeGreaterThan(1);
    }

    @Test
    @DisplayName("The AI's own revealed top card stays on top while the rest of its library is shuffled")
    void keepsTheAisOwnRevealedTop() {
        harness.addToBattlefield(ai, new GoblinSpy());
        List<UUID> library = ids(gd.playerDecks.get(ai.getId()));

        List<GameData> samples = samples();

        assertThat(tops(samples, ai)).containsExactly(library.getFirst());
        assertThat(samples).allSatisfy(sample -> assertThat(ids(sample.playerDecks.get(ai.getId())))
                .containsExactlyInAnyOrderElementsOf(library));
        assertThat(samples).anySatisfy(sample -> assertThat(ids(sample.playerDecks.get(ai.getId())))
                .isNotEqualTo(library));
        assertThat(tops(samples, opponent)).hasSizeGreaterThan(1);
    }

    @Test
    @DisplayName("An opponent's revealed top card stays on top and is never dealt into their hand")
    void keepsTheOpponentsRevealedTop() {
        harness.addToBattlefield(opponent, new GoblinSpy());
        UUID top = gd.playerDecks.get(opponent.getId()).getFirst().getId();
        List<UUID> unseen = Stream.concat(gd.playerHands.get(opponent.getId()).stream(),
                gd.playerDecks.get(opponent.getId()).stream()).map(Card::getId).toList();

        List<GameData> samples = samples();

        assertThat(tops(samples, opponent)).containsExactly(top);
        assertThat(samples).allSatisfy(sample -> {
            List<Card> hand = sample.playerHands.get(opponent.getId());
            List<Card> library = sample.playerDecks.get(opponent.getId());
            assertThat(hand).hasSize(2);
            assertThat(ids(hand)).doesNotContain(top);
            assertThat(Stream.concat(hand.stream(), library.stream()).map(Card::getId))
                    .containsExactlyInAnyOrderElementsOf(unseen);
        });
        assertThat(samples).anySatisfy(sample -> assertThat(ids(sample.playerHands.get(opponent.getId())))
                .isNotEqualTo(ids(gd.playerHands.get(opponent.getId()))));
    }

    @Test
    @DisplayName("Determinizing leaves the real game untouched")
    void leavesTheRealGameAlone() {
        List<UUID> library = ids(gd.playerDecks.get(opponent.getId()));
        List<UUID> hand = ids(gd.playerHands.get(opponent.getId()));

        samples();

        assertThat(ids(gd.playerDecks.get(opponent.getId()))).isEqualTo(library);
        assertThat(ids(gd.playerHands.get(opponent.getId()))).isEqualTo(hand);
    }

    @Test
    @DisplayName("A search simulates every iteration with the revealed top card on top")
    void theSearchKeepsARevealedTop() {
        harness.addToBattlefield(ai, new GoblinSpy());
        UUID top = gd.playerDecks.get(ai.getId()).getFirst().getId();
        Set<UUID> simulatedTops = new HashSet<>();
        GameSimulator simulator = new TopRecordingSimulator(simulatedTops);

        new MCTSEngine(simulator, 42L, SAMPLES).search(gd, ai.getId(), SAMPLES,
                List.of(new SimulationAction.PassPriority(), new SimulationAction.DeclareAttackers(List.of(0))));

        assertThat(simulatedTops).containsExactly(top);
    }

    @Test
    @DisplayName("Each simulated future has random results of its own, not those the real game will have")
    void simulationsDontForeseeTheRealGame() {
        gd.random = new GameRandom(42);

        List<List<Integer>> futures = samples().stream().map(sample -> rolls(sample.random)).toList();

        List<Integer> real = rolls(gd.random);
        assertThat(futures).doesNotHaveDuplicates().doesNotContain(real);
        assertThat(real).as("simulating drew nothing from the real game").isEqualTo(rolls(new GameRandom(42)));
    }

    @Test
    @DisplayName("A seeded search simulates the same random results again")
    void seededSimulationsRepeat() {
        assertThat(samples().stream().map(sample -> rolls(sample.random)).toList())
                .isEqualTo(samples().stream().map(sample -> rolls(sample.random)).toList());
    }

    private static List<Integer> rolls(GameRandom random) {
        return IntStream.range(0, 10).map(i -> random.rollDie(1_000)).boxed().toList();
    }

    /** Records the AI's top card in the state each iteration first acts on, then fails the iteration. */
    private static class TopRecordingSimulator extends GameSimulator {

        private final Set<UUID> tops;

        TopRecordingSimulator(Set<UUID> tops) {
            super(bean(GameService.class), bean(GameQueryService.class), bean(BlockLegalityService.class),
                    bean(GameActionAvailabilityService.class), bean(CastingCostService.class),
                    bean(GameRegistry.class), bean(CombatAttackService.class), bean(ValidTargetService.class),
                    bean(CombatBlockService.class), bean(CastingPermissionService.class),
                    bean(CastTargetSupport.class), bean(RulesEventPipeline.class));
            this.tops = tops;
        }

        private static <T> T bean(Class<T> type) {
            return HeadlessSimulationContext.getContext().getBean(type);
        }

        @Override
        public void applyAction(GameData gd, UUID playerId, SimulationAction action) {
            tops.add(gd.playerDecks.get(playerId).getFirst().getId());
            throw new IllegalStateException("recorded");
        }
    }
}
