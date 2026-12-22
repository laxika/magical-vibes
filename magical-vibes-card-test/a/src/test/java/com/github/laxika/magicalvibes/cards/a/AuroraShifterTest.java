package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cytoshape;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.StealerOfSecrets;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuroraShifter.class, AirElemental.class, Cytoshape.class, GrizzlyBears.class, StealerOfSecrets.class})
class AuroraShifterTest extends BaseCardTest {

    @Test
    @DisplayName("Dealing combat damage to a player gives that many energy counters")
    void gainsEnergyEqualToCombatDamageDealtToPlayer() {
        addCreatureReady(player1, new AuroraShifter());

        declareAttackers(List.of(0));
        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Paying two energy copies another creature, and the copy still gives energy for combat damage")
    void payingEnergyCopiesAnotherCreatureAndRetainsCombatDamageTrigger() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        Permanent elemental = addCreatureReady(player1, new AirElemental());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        advanceToBeginningOfCombat(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isFalse();
        harness.handlePermanentChosen(player1, elemental.getId());
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isFalse();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isTrue();

        declareAttackers(player1, List.of(0));
        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Without energy Aurora Shifter doesn't become a copy")
    void cannotCopyWithoutEnoughEnergy() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        addCreatureReady(player1, new AirElemental());

        advanceToBeginningOfCombat(player1);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, false);
        }
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The target is chosen after paying and must be another creature you control")
    void beginningOfCombatTargetMustBeAnotherCreatureYouControl() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        Permanent ownBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingBear = addCreatureReady(player2, new GrizzlyBears());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        advanceToBeginningOfCombat(player1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).contains(ownBear.getId())
                .doesNotContain(aurora.getId(), opposingBear.getId());
    }

    @Test
    @DisplayName("The energy can be paid even when there is no other creature to copy")
    void canPayEnergyEvenWhenThereIsNoOtherCreatureToCopy() {
        addCreatureReady(player1, new AuroraShifter());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            advanceToBeginningOfCombat(player1);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            resolveAllTriggers();
        });

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Declining the payment spends no energy and chooses no target")
    void decliningPaymentDoesNotChooseATargetOrSpendEnergy() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        addCreatureReady(player1, new AirElemental());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            advanceToBeginningOfCombat(player1);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, false);
            resolveAllTriggers();
        });

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The copy ability doesn't trigger at the beginning of combat on an opponent's turn")
    void doesNotTriggerAtBeginningOfOpponentsCombat() {
        addCreatureReady(player1, new AuroraShifter());
        addCreatureReady(player1, new AirElemental());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        advanceToBeginningOfCombat(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("A copy of a creature with its own combat damage trigger has both that trigger and the energy trigger")
    void copyHasCopiedAndKeptCombatDamageTriggers() {
        addCreatureReady(player1, new AuroraShifter());
        Permanent stealer = addCreatureReady(player1, new StealerOfSecrets());
        harness.setHand(player1, List.of());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            payEnergyAndTarget(stealer);
            resolveAllTriggers();
        });
        attackWithAurora();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("The copy keeps the beginning of combat ability and can become another creature on a later turn")
    void copyCanBecomeAnotherCreatureOnLaterTurn() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        Permanent elemental = addCreatureReady(player1, new AirElemental());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        gd.playerEnergyCounters.put(player1.getId(), 4);

        copyOnThisTurnThenOnNextTurn(elemental, bears);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectivePower(gd, aurora)).isEqualTo(2);
    }

    @Test
    @DisplayName("Becoming another creature on a later turn drops the combat damage trigger of the creature copied before")
    void laterCopyDropsEarlierCopiedCombatDamageTrigger() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        Permanent stealer = addCreatureReady(player1, new StealerOfSecrets());
        Permanent elemental = addCreatureReady(player1, new AirElemental());
        gd.playerEnergyCounters.put(player1.getId(), 4);

        copyOnThisTurnThenOnNextTurn(stealer, elemental);
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isTrue();
        harness.setHand(player1, List.of());
        attackWithAurora();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("The copy doesn't keep a combat damage trigger Aurora Shifter had only from another copy effect")
    void copyDoesNotKeepCombatDamageTriggerFromAnotherCopyEffect() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        becomeElementalAfterCytoshapeIntoStealer(aurora);

        attackWithAurora();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The copy gives energy even if Aurora Shifter became another creature before the ability resolved")
    void copyGivesEnergyAfterAuroraLostItsAbilitiesInResponse() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        becomeElementalAfterCytoshapeIntoStealer(aurora);

        attackWithAurora();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("The copy lasts after an older until-end-of-turn copy effect ends")
    void copyOutlastsOlderTemporaryCopyEffect() {
        Permanent aurora = addCreatureReady(player1, new AuroraShifter());
        becomeElementalAfterCytoshapeIntoStealer(aurora);

        harness.setHand(player2, List.of());
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isTrue();
        assertThat(gqs.getEffectivePower(gd, aurora)).isEqualTo(4);
    }

    private void advanceToBeginningOfCombat(Player activePlayer) {
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }

    /** Pays for the beginning of combat ability and puts the reflexive ability on the stack targeting {@code target}. */
    private void payEnergyAndTarget(Permanent target) {
        advanceToBeginningOfCombat(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
    }

    private void copyOnThisTurnThenOnNextTurn(Permanent first, Permanent second) {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            payEnergyAndTarget(first);
            resolveAllTriggers();
        });
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        harness.passUntilWithNoAttackers(player1, TurnStep.UPKEEP);
        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            payEnergyAndTarget(second);
            resolveAllTriggers();
        });
    }

    /**
     * With the reflexive ability targeting an Air Elemental on the stack, makes {@code aurora} a copy of Stealer of
     * Secrets until end of turn, then resolves the reflexive ability. Leaves player1 with no cards in hand.
     */
    private void becomeElementalAfterCytoshapeIntoStealer(Permanent aurora) {
        Permanent elemental = addCreatureReady(player1, new AirElemental());
        Permanent stealer = addCreatureReady(player1, new StealerOfSecrets());
        harness.setHand(player1, List.of(new Cytoshape()));
        gd.playerEnergyCounters.put(player1.getId(), 2);

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            payEnergyAndTarget(elemental);
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.castAndResolveInstant(player1, 0, aurora.getId());
            harness.handlePermanentChosen(player1, stealer.getId());
            assertThat(gqs.getEffectivePower(gd, aurora)).isEqualTo(2);
            assertThat(gd.stack).hasSize(1);
            resolveAllTriggers();
        });
        assertThat(gqs.hasKeyword(gd, aurora, Keyword.FLYING)).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void attackWithAurora() {
        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();
    }
}
