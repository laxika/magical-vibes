package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MonasterySwiftspear;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnointerOfValor.class, LightningBolt.class, MonasterySwiftspear.class})
class AnointerOfValorTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {3} puts a +1/+1 counter on the attacking creature")
    void paysManaToPutCounterOnAttackingCreature() {
        addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker = addCreatureReady(player1, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        declareAttackers(player1, List.of(1));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Declining to pay puts no counter on the attacking creature")
    void decliningPaymentDoesNotPutCounterOnAttacker() {
        addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker = addCreatureReady(player1, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        declareAttackers(player1, List.of(1));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        // Declining auto-passes into the next combat step, which empties the mana pool.
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Triggers when an opponent's creature attacks and can put the counter on it")
    void triggersForOpponentsAttackingCreature() {
        addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker = addCreatureReady(player2, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers separately for each attacking creature")
    void triggersOnceForEachAttackingCreature() {
        addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker1 = addCreatureReady(player2, new MonasterySwiftspear());
        Permanent attacker2 = addCreatureReady(player2, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        declareAttackers(player2, List.of(0, 1));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(attacker1.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(attacker2.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Paying puts a second ability on the stack before the counter is placed")
    void payingCreatesASeparateTriggerBeforeTheCounterIsPlaced() {
        addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker = addCreatureReady(player1, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        declareAttackers(player1, List.of(1));
        harness.passBothPriorities();
        harness.withAutoStop(gd.currentStep, () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();

        harness.passBothPriorities();

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers for its own attack and can put the counter on itself")
    void canPutCounterOnItselfWhenItAttacks() {
        Permanent attacker = addCreatureReady(player1, new AnointerOfValor());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The payment can be made only once for each attacking creature")
    void canPayOnlyOnceForEachAttacker() {
        addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker = addCreatureReady(player1, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player1, List.of(1));
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
            assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(3);
        });
    }

    @Test
    @DisplayName("Puts no counter on any creature when the attacker dies in response to the second ability")
    void attackerDyingInResponseGetsNoCounter() {
        Permanent anointer = addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker = addCreatureReady(player1, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player1, List.of(1));
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            harness.castAndResolveInstant(player2, 0, attacker.getId());

            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(anointer);
            assertThat(gd.stack).hasSize(1);

            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            assertThat(anointer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        });
    }

    @Test
    @DisplayName("Its controller can still pay for the counter after Anointer of Valor dies in response to the trigger")
    void triggerResolvesAfterAnointerDies() {
        Permanent anointer = addCreatureReady(player1, new AnointerOfValor());
        Permanent attacker = addCreatureReady(player1, new MonasterySwiftspear());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player2, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player1, List.of(1));
            harness.castAndResolveInstant(player2, 0, anointer.getId());
            harness.castAndResolveInstant(player2, 0, anointer.getId());
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(attacker);

            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();

            assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        });
    }
}
