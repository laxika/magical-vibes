package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ConsulateSkygate;
import com.github.laxika.magicalvibes.cards.p.PropheticPrism;
import com.github.laxika.magicalvibes.cards.s.SelectForInspection;
import com.github.laxika.magicalvibes.cards.t.TwilightsCall;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherstormRoc.class, ConsulateSkygate.class, PropheticPrism.class, SelectForInspection.class,
        TwilightsCall.class})
class AetherstormRocTest extends BaseCardTest {

    @Test
    @DisplayName("Gains an energy counter when it enters and when another creature enters")
    void gainsEnergyFromCreatureEntries() {
        harness.setHand(player1, List.of(new AetherstormRoc()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);

        harness.setHand(player1, List.of(new ConsulateSkygate()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("May pay energy on attack to grow and tap a defending creature")
    void paysEnergyOnAttack() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(victim.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Cannot pay the attack cost without enough energy")
    void cannotPayWithoutEnoughEnergy() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());

        declareAttackers(List.of(0));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class))
                .isNotNull();
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(victim.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Gains an energy for each creature its controller has enter at the same time as it")
    void creaturesEnteringSimultaneouslyEachGrantEnergy() {
        harness.setGraveyard(player1, List.of(new AetherstormRoc(), new ConsulateSkygate()));
        harness.setGraveyard(player2, List.of(new ConsulateSkygate()));
        harness.setHand(player1, List.of(new TwilightsCall()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Consulate Skygate");
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Doesn't gain energy when a noncreature artifact enters")
    void noncreatureEnteringDoesNotGrantEnergy() {
        addCreatureReady(player1, new AetherstormRoc());
        harness.setLibrary(player1, List.of(new ConsulateSkygate()));
        harness.setHand(player1, List.of(new PropheticPrism()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Prophetic Prism");
        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Pays only once per attack even with enough energy for two payments")
    void paysOnlyOncePerAttack() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        gd.playerEnergyCounters.put(player1.getId(), 4);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(victim.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can target an already tapped creature and still grow")
    void growsWhenTargetIsAlreadyTapped() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        victim.tap();
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(victim.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Declining the payment keeps the energy and does nothing")
    void mayDeclineEnergyPayment() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(victim.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can choose no target and still pay to grow")
    void mayPayWithoutChoosingAnAvailableTarget() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        gd.playerEnergyCounters.put(player1.getId(), 3);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(victim.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can pay to grow when the defending player controls no creatures")
    void mayPayWhenDefenderControlsNoCreatures() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A single energy counter can't pay the attack cost and isn't lost")
    void oneEnergyCannotPayTheAttackCost() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(victim.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Doesn't gain energy when an opponent's creature enters")
    void opposingCreatureEnteringDoesNotGrantEnergy() {
        addCreatureReady(player1, new AetherstormRoc());
        harness.setHand(player2, List.of(new ConsulateSkygate()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);

        harness.castCreature(player2, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Can't target a creature the attacking player controls")
    void cannotTargetAnAttackingPlayersCreature() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent ally = addCreatureReady(player1, new ConsulateSkygate());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(ally.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(ally.isTapped()).isFalse();
        assertThat(victim.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The attack trigger doesn't resolve and offers no payment when its target becomes illegal")
    void losingTheChosenTargetPreventsPaymentAndGrowth() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        victim.tap();
        gd.playerEnergyCounters.put(player1.getId(), 2);
        harness.setHand(player1, List.of(new SelectForInspection()));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.castAndResolveInstant(player1, 0, victim.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(victim);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(roc.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The attack trigger can still be paid to tap its target after the Roc leaves the battlefield")
    void attackTriggerStillTapsTargetAfterRocLeavesBattlefield() {
        Permanent roc = addCreatureReady(player1, new AetherstormRoc());
        Permanent victim = addCreatureReady(player2, new ConsulateSkygate());
        gd.playerEnergyCounters.put(player1.getId(), 2);
        harness.setHand(player1, List.of(new SelectForInspection()));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.castAndResolveInstant(player1, 0, roc.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(roc);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(victim.isTapped()).isTrue();
    }
}
