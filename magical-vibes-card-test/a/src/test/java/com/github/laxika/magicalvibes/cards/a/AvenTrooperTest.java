package com.github.laxika.magicalvibes.cards.a;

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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(AvenTrooper.class)
class AvenTrooperTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {2}{W} and discarding a card gives +1/+2")
    void discardingACardAndPayingManaBoostsAvenTrooper() {
        Permanent trooper = addCreatureReady(player1, new AvenTrooper());
        harness.setHand(player1, List.of(new AvenTrooper()));
        prepareAbilityActivation();

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardCostChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, trooper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, trooper)).isEqualTo(3);
        harness.assertInGraveyard(player1, "Aven Trooper");
    }

    @Test
    @DisplayName("The boost lasts through the end step and is gone on the next turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent trooper = addCreatureReady(player1, new AvenTrooper());
        harness.setHand(player1, List.of(new AvenTrooper()));
        prepareAbilityActivation();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.passUntil(TurnStep.END_STEP);

        assertThat(gqs.getEffectivePower(gd, trooper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, trooper)).isEqualTo(3);

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, trooper)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, trooper)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can't be activated with an empty hand")
    void cannotActivateWithoutACardToDiscard() {
        addCreatureReady(player1, new AvenTrooper());
        harness.setHand(player1, List.of());
        prepareAbilityActivation();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The card is discarded on activation, before the boost resolves")
    void discardIsPaidBeforeTheBoostResolves() {
        Permanent trooper = addCreatureReady(player1, new AvenTrooper());
        harness.setHand(player1, List.of(new AvenTrooper()));
        prepareAbilityActivation();

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Aven Trooper");
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, trooper)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, trooper)).isEqualTo(1);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, trooper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, trooper)).isEqualTo(3);
    }

    @Test
    @DisplayName("Repeated activations accumulate and boost only the activated creature")
    void repeatedActivationsAccumulateAndOnlyBoostTheirSource() {
        Permanent trooper = addCreatureReady(player1, new AvenTrooper());
        Permanent otherTrooper = addCreatureReady(player1, new AvenTrooper());
        harness.setHand(player1, List.of(new AvenTrooper(), new AvenTrooper()));
        prepareAbilityActivation();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, trooper)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, trooper)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, otherTrooper)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, otherTrooper)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Can be activated while tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent trooper = harness.addToBattlefieldAndReturn(player1, new AvenTrooper());
        trooper.setSummoningSick(true);
        trooper.tap();
        harness.setHand(player1, List.of(new AvenTrooper()));
        prepareAbilityActivation();

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, trooper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, trooper)).isEqualTo(3);
        assertThat(trooper.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Without white mana it can't be activated and no card is discarded")
    void cannotActivateWithoutWhiteMana() {
        addCreatureReady(player1, new AvenTrooper());
        AvenTrooper cardInHand = new AvenTrooper();
        harness.setHand(player1, List.of(cardInHand));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(cardInHand);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The activating player chooses which card to discard")
    void playerChoosesWhichCardToDiscard() {
        addCreatureReady(player1, new AvenTrooper());
        AvenTrooper kept = new AvenTrooper();
        AvenTrooper discarded = new AvenTrooper();
        harness.setHand(player1, List.of(kept, discarded));
        prepareAbilityActivation();

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    private void prepareAbilityActivation() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
    }
}
