package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.b.BlueSunsTwilight;
import com.github.laxika.magicalvibes.cards.b.ButcherOrgg;
import com.github.laxika.magicalvibes.cards.c.ChamberSentry;
import com.github.laxika.magicalvibes.cards.d.Dominate;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GeologicalAppraiser;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GuffRewritesHistory;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.MechtitanCore;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.q.QuillmaneBaku;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.testutil.BlockFixtures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;

/** An AI answers what the engine asks it so that the engine accepts it, and a game goes on even if one was refused. */
@Tag("scryfall")
@DisplayName("No answer the engine refuses makes a game against the AI stand still")
class AiRefusalTest extends HardAiDecisionEngineTestSupport {

    private FuzzLogWatcher watcher;

    @BeforeEach
    void aiHasPriority() {
        pinLibrariesAndHands();
        giveAiPriority(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        watcher = FuzzLogWatcher.install();
    }

    @AfterEach
    void stopWatching() {
        watcher.uninstall();
    }

    /** Lets {@code ai} decide until it is neither asked anything nor going to act with priority. */
    private void play(AiDecisionEngine ai) {
        for (int i = 0; i < 6 && !passed() && (gd.interaction.isAwaitingInput() || gd.stack.isEmpty()); i++) {
            ai.handleEvent(gd.interaction.isAwaitingInput() ? AiDecisionKind.INTERACTION : AiDecisionKind.GAME_STATE);
        }
    }

    private boolean passed() {
        return gd.priorityPassedBy.contains(player1.getId());
    }

    private void assertNothingWasRefused() {
        assertThat(watcher.drainFailures()).isEmpty();
        assertThat(watcher.recentRejections()).isEmpty();
    }

    private Permanent readyPermanent(Card card, CounterType counterType, int counters) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, card);
        permanent.setCounterCount(counterType, counters);
        permanent.setSummoningSick(false);
        return permanent;
    }

    private Permanent bakuWithBearsToReturn(int counters) {
        Permanent baku = readyPermanent(new QuillmaneBaku(), CounterType.KI, counters);
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        return baku;
    }

    @Test
    @DisplayName("With too few counters for any creature's mana value, the AI keeps them and passes priority")
    void tooFewCountersForAnyTarget() {
        Permanent baku = bakuWithBearsToReturn(1);

        play(createAi(Difficulty.HARD));

        assertThat(passed()).isTrue();
        assertThat(baku.getCounterCount(CounterType.KI)).isEqualTo(1);
        assertNothingWasRefused();
    }

    @Test
    @DisplayName("An ability whose target's mana value is at most X removes only as many counters as its target needs")
    void removesTheCountersItsTargetNeeds() {
        Permanent baku = bakuWithBearsToReturn(4);

        play(createAi(Difficulty.HARD));

        assertThat(gd.stack).singleElement().extracting(StackEntry::getXValue).isEqualTo(2);
        assertThat(baku.getCounterCount(CounterType.KI)).isEqualTo(2);
        assertNothingWasRefused();
    }

    @Test
    @DisplayName("An ability that costs {X} and X counters removes no more counters than the AI has mana for")
    void removesNoMoreCountersThanItCanPayFor() {
        readyPermanent(new ChamberSentry(), CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());

        play(createAi(Difficulty.HARD));

        assertThat(gd.stack).singleElement().extracting(StackEntry::getXValue).isEqualTo(2);
        assertNothingWasRefused();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("A spell whose target's mana value is at most X is cast with an X its target allows")
    void castsASpellWithAnXItsTargetAllows(Difficulty difficulty) {
        for (Card spell : List.of(new Dominate(), new BlueSunsTwilight())) {
            gd.stack.clear();
            gd.playerBattlefields.get(player1.getId()).clear();
            gd.playerBattlefields.get(player2.getId()).clear();
            giveAiPriority(player1);
            harness.setHand(player1, List.of(spell));
            givePlayerIslands(player1, 6);
            harness.addToBattlefield(player2, new HillGiant());
            harness.addToBattlefield(player2, new GrizzlyBears());

            play(createAi(difficulty));

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(spell);
                Permanent target = harness.getGameQueryService().findPermanentById(gd, entry.getTargetId());
                assertThat(target.getCard().getManaValue()).isLessThanOrEqualTo(entry.getXValue());
            });
            assertNothingWasRefused();
        }
    }

    /** {@code library} under a resolving Geological Appraiser's discover, its first question waiting for player1. */
    private void discover(Card... library) {
        harness.setLibrary(player1, List.of(library));
        harness.setHand(player1, List.of(new GeologicalAppraiser()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        while (!gd.stack.isEmpty() && !gd.interaction.isAwaitingInput()) {
            harness.passBothPriorities();
        }
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("A discovered spell that takes one target for each player gets one permanent of each")
    void discoveredSpellTakesOneTargetForEachPlayer(Difficulty difficulty) {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());
        Card guff = new GuffRewritesHistory();
        discover(guff);

        play(createAi(difficulty));

        assertThat(gd.stack).filteredOn(entry -> entry.getCard() == guff).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetIds()).extracting(this::controllerOf)
                        .containsExactlyInAnyOrder(player1.getId(), player2.getId()));
        assertNothingWasRefused();
    }

    private UUID controllerOf(UUID permanentId) {
        return harness.getGameQueryService().findPermanentController(gd, permanentId);
    }

    @Test
    @DisplayName("When the engine refuses the X of an activation and drops it, the AI gives the ability up and passes")
    void givesUpAnActivationWhoseXWasRefused() {
        bakuWithBearsToReturn(1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, gd.playerBattlefields.get(player2.getId()).getFirst().getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();

        createAi(Difficulty.HARD).handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(passed()).isTrue();
        assertThat(watcher.drainFailures()).singleElement().asString().contains("Activation refused");
    }

    @Test
    @DisplayName("An activation the engine refuses outright is given up: the same decision goes on and passes priority")
    void givesUpARefusedActivation() {
        Permanent baku = bakuWithBearsToReturn(4);
        int bakuIndex = gd.playerBattlefields.get(player1.getId()).indexOf(baku);
        GameService refusing = Mockito.spy(harness.getGameService());
        Mockito.doThrow(new IllegalStateException("no such activation")).when(refusing).activateAbility(any(), any(),
                eq(bakuIndex), any(), any(), any(), any(), any(), any(), any());

        createAi(Difficulty.HARD, refusing).handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(passed()).isTrue();
        assertThat(watcher.drainFailures()).singleElement().asString().contains("Activation refused");
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("When its answer is refused and the question stays, the AI gives another answer")
    void answersAgainAfterARefusal(Difficulty difficulty) {
        Card bears = new GrizzlyBears();
        discover(bears);
        GameService refusing = Mockito.spy(harness.getGameService());
        Mockito.doThrow(new IllegalArgumentException("not that one")).doCallRealMethod().when(refusing)
                .handleInteractionAnswer(any(), any(), any());

        createAi(difficulty, refusing).handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(watcher.drainFailures()).singleElement().asString().contains("Answer refused");
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("When its choice for a spell cast during a resolution is refused, the AI gives the cast up")
    void givesUpAFreeCastWhoseAnswerWasRefused(Difficulty difficulty) {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card shock = new Shock();
        discover(shock);
        createAi(difficulty).handleEvent(AiDecisionKind.INTERACTION);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        GameService refusing = Mockito.spy(harness.getGameService());
        Mockito.doThrow(new IllegalArgumentException("not that one")).when(refusing)
                .handleInteractionAnswer(any(), any(), any());

        createAi(difficulty, refusing).handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shock);
        assertThat(watcher.drainFailures()).singleElement().asString().contains("Answer refused");
    }

    /** player1's combat damage step, with {@code attacker} attacking and {@code blocker} blocking it. */
    private void combatDamage(Permanent attacker, Permanent blocker) {
        attacker.setAttacking(true);
        if (blocker != null) {
            blocker.setBlocking(true);
            BlockFixtures.blockAttackerAt(gd, blocker, 0);
        }
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.CombatDamageAssignment.class)).isNotNull();
    }

    private Permanent ready(Player player, Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("A blocker that may divide its damage among its own side deals all of it to the attacker")
    void blockerSparesItsOwnSide(Difficulty difficulty) {
        harness.forceActivePlayer(player2);
        Permanent attacker = ready(player2, new HillGiant());
        Permanent orgg = ready(player1, new ButcherOrgg());
        Permanent bears = ready(player1, new GrizzlyBears());
        combatDamage(attacker, orgg);

        createAi(difficulty).handleEvent(AiDecisionKind.COMBAT_DAMAGE_ASSIGNMENT);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(attacker);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(orgg, bears);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertNothingWasRefused();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("An attacker of a planeswalker that divides its damage among creatures gives the rest to their controller")
    void attackerOfAPlaneswalkerDividesAmongThePlayerAndCreatures(Difficulty difficulty) {
        Permanent orgg = ready(player1, new ButcherOrgg());
        Permanent bears = ready(player2, new GrizzlyBears());
        Permanent planeswalker = ready(player2, new AjaniGoldmane());
        planeswalker.setCounterCount(CounterType.LOYALTY, 4);
        orgg.setAttackTarget(planeswalker.getId());
        combatDamage(orgg, null);

        createAi(difficulty).handleEvent(AiDecisionKind.COMBAT_DAMAGE_ASSIGNMENT);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears).contains(planeswalker);
        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        assertNothingWasRefused();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("When its combat damage assignment is refused, the AI assigns the damage another way")
    void assignsCombatDamageAgainAfterARefusal(Difficulty difficulty) {
        Permanent orgg = ready(player1, new ButcherOrgg());
        Permanent giant = ready(player2, new HillGiant());
        combatDamage(orgg, giant);
        GameService refusing = Mockito.spy(harness.getGameService());
        Mockito.doThrow(new IllegalStateException("not that way")).when(refusing)
                .handleCombatDamageAssigned(any(), any(), anyInt(), any());

        createAi(difficulty, refusing).handleEvent(AiDecisionKind.COMBAT_DAMAGE_ASSIGNMENT);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CombatDamageAssignment.class)).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(giant);
        assertThat(watcher.drainFailures()).singleElement().asString().contains("Answer refused");
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("Asked for exactly four artifacts to exile as an activation cost, the AI chooses four of the six it has")
    void exilesExactlyAsManyArtifactsAsTheCostTakes(Difficulty difficulty) {
        harness.addToBattlefield(player1, new MechtitanCore());
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(player1, new Ornithopter());
        }
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();

        createAi(difficulty).handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(5);
        assertNothingWasRefused();
    }
}
