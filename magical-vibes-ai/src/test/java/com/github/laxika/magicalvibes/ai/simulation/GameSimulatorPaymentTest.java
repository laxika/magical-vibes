package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.cards.a.ArchangelOfTithes;
import com.github.laxika.magicalvibes.cards.b.BairdStewardOfArgive;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LairOfTheHydra;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.m.ManaLeak;
import com.github.laxika.magicalvibes.cards.p.PentadPrism;
import com.github.laxika.magicalvibes.cards.p.Prismite;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("The simulated player pays for abilities, combat and what it is asked by the plan the live AI pays by")
class GameSimulatorPaymentTest {

    private GameTestHarness harness;
    private Player player;
    private Player opponent;
    private GameData gd;
    private GameSimulator simulator;

    @BeforeEach
    void playerOnesMainPhase() {
        harness = new GameTestHarness();
        player = harness.getPlayer1();
        opponent = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        simulator = HeadlessSimulationContext.getSimulator();
        harness.setHand(player, List.of());
        harness.setHand(opponent, List.of());
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private Permanent put(Player controller, Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(controller, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    private int mana(Player of) {
        return gd.playerManaPools.get(of.getId()).getTotal();
    }

    private void declareAttackersStep() {
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.inMutationScope(() -> harness.getCombatAttackService().handleDeclareAttackersStep(gd));
    }

    @Test
    @CardUsed({ShivanDragon.class, Prismite.class, Forest.class})
    @DisplayName("An ability is enumerated only when its plan pays it, and activated with that mana")
    void activatesWithConvertedMana() {
        Permanent dragon = put(player, new ShivanDragon());
        put(player, new Prismite());
        put(player, new Forest());
        SimulationAction activation = new SimulationAction.ActivateAbility(dragon.getId(), 0, null, null);
        assertThat(simulator.getLegalActions(gd, player.getId())).doesNotContain(activation);

        put(player, new Forest());
        assertThat(simulator.getLegalActions(gd, player.getId())).contains(activation);
        simulator.applyAction(gd, player.getId(), activation);

        assertThat(gd.stack).hasSize(1);
        assertThat(mana(player)).isZero();
    }

    @Test
    @CardUsed({BairdStewardOfArgive.class, GrizzlyBears.class, LlanowarElves.class})
    @DisplayName("As many creatures attack as there is mana for, the mana from none of them")
    void paysAttackTax() {
        Permanent bears = put(player, new GrizzlyBears());
        Permanent elves = put(player, new LlanowarElves());
        put(opponent, new BairdStewardOfArgive());
        declareAttackersStep();

        simulator.applyAction(gd, player.getId(), new SimulationAction.DeclareAttackers(List.of(0, 1)));

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bears.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), elves.getId())).isFalse();
        assertThat(elves.isTapped()).isTrue();
        assertThat(mana(player)).isZero();
    }

    @Test
    @CardUsed({BairdStewardOfArgive.class, GrizzlyBears.class, LotusPetal.class})
    @DisplayName("The chosen creature attacks after an artifact before it is sacrificed for the attack tax")
    void attacksWithChosenCreatureAfterSacrificingForTax() {
        put(player, new LotusPetal());
        Permanent chosen = put(player, new GrizzlyBears());
        Permanent other = put(player, new GrizzlyBears());
        put(opponent, new BairdStewardOfArgive());
        declareAttackersStep();

        simulator.applyAction(gd, player.getId(), new SimulationAction.DeclareAttackers(List.of(1)));

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), chosen.getId())).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), other.getId())).isFalse();
        assertThat(gd.playerBattlefields.get(player.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof LotusPetal);
    }

    @Test
    @CardUsed({BairdStewardOfArgive.class, GrizzlyBears.class})
    @DisplayName("An attack there is no mana for isn't made")
    void leavesOutTheAttackItCannotPay() {
        Permanent bears = put(player, new GrizzlyBears());
        put(opponent, new BairdStewardOfArgive());
        declareAttackersStep();

        simulator.applyAction(gd, player.getId(), new SimulationAction.DeclareAttackers(List.of(0)));

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bears.getId())).isFalse();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({ArchangelOfTithes.class, HillGiant.class, Forest.class})
    @DisplayName("A block is paid for by tapping a land, and isn't made without one")
    void paysBlockTax() {
        put(player, new ArchangelOfTithes());
        Permanent attacker = put(player, new GrizzlyBears());
        for (Permanent creature : gd.playerBattlefields.get(player.getId())) {
            creature.setAttacking(true);
            creature.setAttackTarget(opponent.getId());
        }
        Permanent first = put(opponent, new HillGiant());
        Permanent second = put(opponent, new HillGiant());
        Permanent forest = put(opponent, new Forest());
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        simulator.applyAction(gd, opponent.getId(), new SimulationAction.DeclareBlockers(
                List.of(new int[]{0, 1}, new int[]{1, 1})));

        assertThat(forest.isTapped()).isTrue();
        assertThat(mana(opponent)).isZero();
        assertThat(List.of(first, second)).filteredOn(blocker -> !blocker.getBlockingTargetIds().isEmpty())
                .hasSizeLessThanOrEqualTo(1);
        assertThat(gd.playerBattlefields.get(player.getId())).doesNotContain(attacker);
    }

    @Test
    @CardUsed({ManaLeak.class, GrizzlyBears.class, Forest.class, PentadPrism.class})
    @DisplayName("Yes is an answer to a payment only when it can be paid, and pays it")
    void acceptsWhatItCanPay() {
        put(player, new Forest());
        put(player, new Forest());
        Card bears = new GrizzlyBears();
        harness.castFromHand(player, bears, "{1}{G}");
        harness.passPriority(player);
        harness.setHand(opponent, List.of(new ManaLeak()));
        harness.addMana(opponent, ManaColor.BLUE, 2);
        harness.castInstant(opponent, 0, bears.getId());
        harness.passBothPriorities();
        assertThat(simulator.getLegalActions(gd, player.getId()))
                .containsExactly(new SimulationAction.MayAbilityChoice(false));

        Permanent prism = put(player, new PentadPrism());
        prism.setCounterCount(CounterType.CHARGE, 1);
        assertThat(simulator.getLegalActions(gd, player.getId())).contains(new SimulationAction.MayAbilityChoice(true));
        simulator.applyAction(gd, player.getId(), new SimulationAction.MayAbilityChoice(true));

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == bears);
        assertThat(prism.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(mana(player)).isZero();
    }

    @Test
    @CardUsed({LairOfTheHydra.class, Forest.class})
    @DisplayName("An ability whose X can't be 0 is activated with the X of 1 its plan pays for")
    void announcesLeastLegalX() {
        Permanent lair = put(player, new LairOfTheHydra());
        put(player, new Forest());
        put(player, new Forest());
        SimulationAction activation = new SimulationAction.ActivateAbility(lair.getId(), 1, null, null);
        assertThat(simulator.getLegalActions(gd, player.getId())).contains(activation);

        simulator.applyAction(gd, player.getId(), activation);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getXValue()).isEqualTo(1));
        assertThat(mana(player)).isZero();
    }
}
