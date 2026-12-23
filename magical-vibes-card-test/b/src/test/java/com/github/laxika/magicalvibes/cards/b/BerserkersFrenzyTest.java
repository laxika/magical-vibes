package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.cards.p.PokeyTheScallywagg;
import com.github.laxika.magicalvibes.cards.t.TavernScoundrel;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;

import com.github.laxika.magicalvibes.cards.e.EtaliPrimalStorm;
import com.github.laxika.magicalvibes.cards.h.Hipparion;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.effect.normalfx.D20RollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollD20EffectHandler;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@CardUsed({BerserkersFrenzy.class, BurnishedHart.class, EtaliPrimalStorm.class, Hipparion.class,
        BrazenDwarf.class, PixieGuide.class, PokeyTheScallywagg.class, TavernScoundrel.class})
class BerserkersFrenzyTest extends BaseCardTest {

    private RollD20EffectHandler rollHandler;
    private D20RollService originalD20RollService;

    @BeforeEach
    void captureD20RollService() {
        rollHandler = GameTestEngineContext.get().getBean(RollD20EffectHandler.class);
        originalD20RollService = (D20RollService) ReflectionTestUtils.getField(rollHandler, "d20RollService");
    }

    @AfterEach
    void restoreD20RollService() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", originalD20RollService);
    }

    @Test
    void lowerResultLetsControllerChooseCreaturesThatMustBlock() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(4, 14));
        Permanent attacker = addAttacker();
        Permanent blocker = addCreatureReady(player2, new BurnishedHart());
        castDuringDeclareAttackers();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(attacker.getId(), blocker.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(blocker.getId()));
        assertThat(gd.hasFloatingEffectOnPermanent(blocker.getId(), MustBlockEachCombatEffect.class)).isTrue();

        advanceToBlockerDeclaration();
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of()))
                .isInstanceOf(IllegalStateException.class);

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));
        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    void higherResultLetsControllerChooseTheBlockAssignments() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(14, 15));
        Permanent attacker = addAttacker();
        Permanent blocker = addCreatureReady(player2, new BurnishedHart());
        castDuringDeclareAttackers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        advanceToBlockerDeclaration();

        PendingInteraction.BlockerDeclaration pending =
                gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class);
        assertThat(pending).isNotNull();
        assertThat(pending.decidingPlayerId()).isEqualTo(player1.getId());
        assertThat(pending.choosingForOpponent()).isTrue();

        int blockerIdx = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIdx = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(blockerIdx, attackerIdx)));
        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    void canBeCastBeforeCombatButNotOnceBlockersAreBeingDeclared() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(1, 2));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new BerserkersFrenzy()));
        addMana();
        harness.castAndResolveInstant(player1, 0);
        harness.assertInGraveyard(player1, "Berserker's Frenzy");

        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new BerserkersFrenzy()));
        addMana();
        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void lowResultAllowsChoosingNoCreatures() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(14, 1));
        addAttacker();
        Permanent blocker = addCreatureReady(player2, new BurnishedHart());
        castDuringDeclareAttackers();

        harness.handleMultiplePermanentsChosen(player1, List.of());
        advanceToBlockerDeclaration();
        gs.declareBlockers(gd, player2, List.of());

        assertThat(blocker.isBlocking()).isFalse();
        harness.assertInGraveyard(player1, "Berserker's Frenzy");
    }

    @Test
    void selectedTappedCreatureIsNotRequiredToBlock() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(1, 1));
        addAttacker();
        Permanent blocker = addCreatureReady(player2, new BurnishedHart());
        blocker.tap();
        castDuringDeclareAttackers();

        harness.handleMultiplePermanentsChosen(player1, List.of(blocker.getId()));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, this::advanceToBlockerDeclaration);

        assertThat(blocker.isBlocking()).isFalse();
    }

    @Test
    void highResultAllowsChoosingNoBlockersEvenWhenCreaturesCanBlock() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(20, 20));
        addAttacker();
        Permanent blocker = addCreatureReady(player2, new BurnishedHart());
        castDuringDeclareAttackers();
        advanceToBlockerDeclaration();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of()))
                .isInstanceOf(IllegalStateException.class);
        gs.declareBlockers(gd, player1, List.of());

        assertThat(blocker.isBlocking()).isFalse();
    }

    @Test
    @CardUsed({BerserkersFrenzy.class, BurnishedHart.class, EtaliPrimalStorm.class, Hipparion.class})
    void choosingOpponentBlockersDoesNotAuthorizePayingTheirBlockCosts() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(20, 1));
        Permanent attacker = addCreatureReady(player1, new EtaliPrimalStorm());
        attacker.setAttacking(true);
        attacker.tap();
        Permanent blocker = addCreatureReady(player2, new Hipparion());
        castDuringDeclareAttackers();
        advanceToBlockerDeclaration();
        harness.addMana(player2, ManaColor.WHITE, 1);

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
        assertThat(blocker.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
        assertThat(blocker.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class).chooserId())
                .isEqualTo(player1.getId());

        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> harness.handleMayAbilityChosen(player2, true));
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    void highResultKeepsControlOfBlockingInAnAdditionalCombat() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(20, 1));
        addAttacker();
        Permanent secondAttacker = addCreatureReady(player1, new BurnishedHart());
        addCreatureReady(player2, new BurnishedHart());
        castDuringDeclareAttackers();
        advanceToBlockerDeclaration();
        gs.declareBlockers(gd, player1, List.of());

        PhaseFixtures.addCombatPhases(gd, 1);
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        gs.advanceStep(gd);
        gs.advanceStep(gd);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(secondAttacker);
        gs.declareAttackers(gd, player1, List.of(attackerIndex));

        PendingInteraction.BlockerDeclaration pending =
                gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class);
        assertThat(pending).isNotNull();
        assertThat(pending.decidingPlayerId()).isEqualTo(player1.getId());
        gs.declareBlockers(gd, player1, List.of());
    }

    @Test
    @DisplayName("The two d20 count as one rolled die for abilities that trigger on rolling dice")
    void ignoredRollDoesNotTriggerDiceAbilities() {
        ReflectionTestUtils.setField(rollHandler, "d20RollService", new FixedD20RollService(3, 18));
        harness.addToBattlefield(player1, new BrazenDwarf());
        castBeforeCombat();
        resolveAllTriggers();

        assertThat(gameLogContains("rolls 2 d20 for Berserker's Frenzy and keeps the highest result: 18.")).isTrue();
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Pixie Guide adds a third d20 and only the highest of the three is kept")
    void pixieGuideAddsAThirdDie() {
        FixedD20RollService dice = new FixedD20RollService(3, 5, 18);
        ReflectionTestUtils.setField(dice, "gameQueryService", gqs);
        ReflectionTestUtils.setField(rollHandler, "d20RollService", dice);
        harness.addToBattlefield(player1, new PixieGuide());
        addAttacker();
        castDuringDeclareAttackers();

        assertThat(gameLogContains("keeps the highest result: 18.")).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("Pokey flips a coin for each d20: one heads is a 20, a won flip and no die roll")
    void pokeyFlipsACoinForEachDie() {
        addPokeyAndWatchers();
        try (var coins = mockFlips(false, true)) {
            castBeforeCombat();
        }
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        resolveAllTriggers();

        assertThat(gameLogContains("flips 2 coins for Berserker's Frenzy and keeps the highest result: 20.")).isTrue();
        assertThat(findPermanents(player1, "Treasure")).hasSize(2);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Pokey's two coins both coming up tails is a 1, with no won flip and no die roll")
    void pokeyCoinsBothTailsIsALowResult() {
        addPokeyAndWatchers();
        try (var coins = mockFlips(false, false)) {
            castBeforeCombat();
        }
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(gameLogContains("flips 2 coins for Berserker's Frenzy and keeps the highest result: 1.")).isTrue();
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
        harness.assertLife(player2, 20);
    }

    /** Pokey, an ability that triggers on won coin flips and one that triggers on rolled dice. */
    private void addPokeyAndWatchers() {
        harness.addToBattlefield(player1, new PokeyTheScallywagg());
        harness.addToBattlefield(player1, new TavernScoundrel());
        harness.addToBattlefield(player1, new BrazenDwarf());
    }

    private MockedStatic<ThreadLocalRandom> mockFlips(Boolean first, Boolean... rest) {
        ThreadLocalRandom random = mock(ThreadLocalRandom.class);
        when(random.nextBoolean()).thenReturn(first, rest);
        MockedStatic<ThreadLocalRandom> coins = mockStatic(ThreadLocalRandom.class);
        coins.when(ThreadLocalRandom::current).thenReturn(random);
        return coins;
    }

    private Permanent addAttacker() {
        Permanent attacker = addCreatureReady(player1, new BurnishedHart());
        attacker.setAttacking(true);
        attacker.tap();
        return attacker;
    }

    private void castDuringDeclareAttackers() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new BerserkersFrenzy()));
        addMana();
        harness.castAndResolveInstant(player1, 0);
    }

    private void castBeforeCombat() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new BerserkersFrenzy()));
        addMana();
        harness.castAndResolveInstant(player1, 0);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    private void advanceToBlockerDeclaration() {
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    private static final class FixedD20RollService extends D20RollService {

        private final int[] results;
        private int index;

        private FixedD20RollService(int... results) {
            this.results = results;
        }

        @Override
        public int roll() {
            return results[Math.min(index++, results.length - 1)];
        }
    }
}
