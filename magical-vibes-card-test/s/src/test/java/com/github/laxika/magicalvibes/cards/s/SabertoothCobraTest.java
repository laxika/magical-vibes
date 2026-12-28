package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.g.GiantMantis;
import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.p.PsionicGift;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SabertoothCobra.class, GiantMantis.class, Incinerate.class, PsionicGift.class})
class SabertoothCobraTest extends BaseCardTest {

    private int poison() {
        return gd.playerPoisonCounters.getOrDefault(player2.getId(), 0);
    }

    /** Player1's Sabertooth Cobra deals its combat damage to player2. */
    private void dealCombatDamageToPlayer2() {
        resolveCombat();
        resolveAllTriggers();
    }

    /** Advance to player2's upkeep and resolve the delayed trigger. */
    private void advanceToPlayer2UpkeepObligation() {
        gd.turnNumber = 2;
        advanceToUpkeep(player2);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Combat damage gives the damaged player a poison counter immediately")
    void damageGivesPoison() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        cobra.setAttacking(true);

        dealCombatDamageToPlayer2();

        assertThat(poison()).isEqualTo(1);
    }

    @Test
    @CardUsed(PsionicGift.class)
    @DisplayName("Both damage effects resolve as one triggered ability")
    void damageCreatesOneTriggeredAbility() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        Permanent gift = harness.addToBattlefieldAndReturn(player1, new PsionicGift());
        gift.setAttachedTo(cobra.getId());

        harness.setHand(player2, List.of(new Incinerate()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Not paying before upkeep gives another poison counter without a payment prompt")
    void nonpaymentGivesSecondPoison() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        cobra.setAttacking(true);

        dealCombatDamageToPlayer2();
        advanceToPlayer2UpkeepObligation();

        assertThat(gd.interaction.activeInteraction()).isNull();

        assertThat(poison()).isEqualTo(2);
    }

    @Test
    @DisplayName("Mana available during upkeep cannot pay a cost whose deadline was before upkeep")
    void cannotPayAfterUpkeepBegins() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        cobra.setAttacking(true);

        dealCombatDamageToPlayer2();
        gd.turnNumber = 2;
        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.withAutoStop(TurnStep.UPKEEP, this::resolveAllTriggers);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(poison()).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isEqualTo(2);
    }

    @Test
    @CardUsed(PsionicGift.class)
    @DisplayName("Noncombat damage also gives the damaged player a poison counter")
    void noncombatDamageGivesPoison() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        Permanent gift = harness.addToBattlefieldAndReturn(player1, new PsionicGift());
        gift.setAttachedTo(cobra.getId());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(poison()).isEqualTo(1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
    }

    @Test
    @CardUsed(PsionicGift.class)
    @DisplayName("The delayed poison still applies after the Cobra leaves the battlefield")
    void delayedPoisonSurvivesSourceLeavingBattlefield() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        Permanent gift = harness.addToBattlefieldAndReturn(player1, new PsionicGift());
        gift.setAttachedTo(cobra.getId());

        harness.setHand(player2, List.of(new Incinerate()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.castAndResolveInstant(player2, 0, cobra.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(cobra);
        resolveAllTriggers();

        assertThat(poison()).isEqualTo(1);
        advanceToPlayer2UpkeepObligation();
        assertThat(gd.interaction.activeInteraction()).isNull();

        assertThat(poison()).isEqualTo(2);
    }

    @Test
    @DisplayName("No poison and no upkeep obligation when the Cobra is blocked")
    void blockedCreatesNothing() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        cobra.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new GiantMantis());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        dealCombatDamageToPlayer2();

        assertThat(poison()).isZero();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("The delayed trigger is controlled by the controller of the original damage trigger")
    void delayedTriggerKeepsOriginalController() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        cobra.setAttacking(true);
        dealCombatDamageToPlayer2();

        gd.turnNumber = 2;
        advanceToUpkeep(player2);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The delayed counter waits for the damaged player's upkeep")
    void otherPlayersUpkeepDoesNotGiveSecondPoison() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        cobra.setAttacking(true);
        dealCombatDamageToPlayer2();

        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(poison()).isEqualTo(1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);

        advanceToPlayer2UpkeepObligation();

        assertThat(poison()).isEqualTo(2);
    }

    @Test
    @CardUsed(PsionicGift.class)
    @DisplayName("Damage to the Cobra's own controller also gives poison")
    void damageToOwnControllerGivesPoison() {
        Permanent cobra = addCreatureReady(player1, new SabertoothCobra());
        Permanent gift = harness.addToBattlefieldAndReturn(player1, new PsionicGift());
        gift.setAttachedTo(cobra.getId());

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerPoisonCounters.getOrDefault(player1.getId(), 0)).isEqualTo(1);
        assertThat(poison()).isZero();

        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerPoisonCounters.getOrDefault(player1.getId(), 0)).isEqualTo(2);
        assertThat(poison()).isZero();
    }

    @Test
    @DisplayName("Each Cobra's damage creates its own immediate and delayed counter")
    void multipleCobrasGiveIndependentCounters() {
        addCreatureReady(player1, new SabertoothCobra()).setAttacking(true);
        addCreatureReady(player1, new SabertoothCobra()).setAttacking(true);

        dealCombatDamageToPlayer2();

        assertThat(poison()).isEqualTo(2);
        advanceToPlayer2UpkeepObligation();

        assertThat(poison()).isEqualTo(4);
    }
    @Test
    @DisplayName("Paying {2} before upkeep prevents the second poison counter")
    void payingBeforeUpkeepPreventsSecondPoison() {
        SabertoothCobra cobraCard = new SabertoothCobra();
        Permanent cobra = addCreatureReady(player1, cobraCard);
        cobra.setAttacking(true);
        dealCombatDamageToPlayer2();

        harness.passPriority(player1);
        harness.addMana(player2, ManaColor.WHITE, 2);
        gs.payDelayedTriggerCost(gd, player2, cobraCard.getId(), player2.getId());

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isZero();

        advanceToPlayer2UpkeepObligation();

        assertThat(poison()).isEqualTo(1);
    }

    @Test
    @DisplayName("Only the poisoned player can pay, and only with enough mana")
    void onlyPoisonedPlayerCanPayWithEnoughMana() {
        SabertoothCobra cobraCard = new SabertoothCobra();
        Permanent cobra = addCreatureReady(player1, cobraCard);
        cobra.setAttacking(true);
        dealCombatDamageToPlayer2();
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> gs.payDelayedTriggerCost(gd, player1, cobraCard.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.passPriority(player1);
        harness.addMana(player2, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> gs.payDelayedTriggerCost(gd, player2, cobraCard.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
    }
}
