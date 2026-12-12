package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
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

@CardUsed({TomakulPhoenix.class, Shock.class, TurnToFrog.class})
class TomakulPhoenixTest extends BaseCardTest {

    @Test
    @DisplayName("Perpetually gets +2/+2 when it dies")
    void perpetuallyBoostsItselfWhenItDies() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new TomakulPhoenix());
        destroyWithShock(phoenix);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(phoenix.getCard().getId())
                        && gqs.getEffectiveCardPower(gd, card) == 4
                        && gqs.getEffectiveCardToughness(gd, card) == 4);
    }

    @Test
    @DisplayName("Pays its power plus red mana to return from the graveyard")
    void paysDynamicPowerAndRedManaToReturn() {
        TomakulPhoenix phoenix = new TomakulPhoenix();
        harness.setGraveyard(player1, List.of(phoenix));

        advanceToCombat(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.pendingMayAbilities.getFirst().manaCost()).isEqualTo("{2}{R}");
        // Mana empties between steps (CR 500.5), so it is added once the trigger asks for payment.
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(phoenix.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(phoenix.getId()));
    }

    @Test
    @DisplayName("The return cost reads its perpetually raised power in the graveyard")
    void returnCostReadsPerpetuallyRaisedPower() {
        TomakulPhoenix phoenix = new TomakulPhoenix();
        harness.setGraveyard(player1, List.of(phoenix));
        gd.perpetualCardPowerToughnessModifiers.put(phoenix.getId(), new CardPowerToughnessModifier(2, 2));

        advanceToCombat(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities.getFirst().manaCost()).isEqualTo("{4}{R}");
    }

    @Test
    @DisplayName("Declining the return payment leaves it in the graveyard")
    void decliningReturnPaymentKeepsItInGraveyard() {
        TomakulPhoenix phoenix = new TomakulPhoenix();
        harness.setGraveyard(player1, List.of(phoenix));

        advanceToCombat(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(phoenix.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(phoenix.getId()));
    }

    @Test
    @DisplayName("Its perpetual +2/+2 from dying applies in layer 7c, after a base power and toughness is set (CR 613.4c)")
    void perpetualBoostFromTheGraveyardAppliesAfterABaseSet() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new TomakulPhoenix());
        destroyWithShock(phoenix);

        advanceToCombat(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(phoenix.getCard().getId()))
                .findFirst().orElseThrow();

        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.clearPriorityPassed();
        harness.castInstant(player1, 0, returned.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(3);
    }

    private void destroyWithShock(Permanent target) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A Phoenix exiled from the graveyard before its death ability resolves isn't boosted (CR 400.7)")
    void phoenixExiledFromTheGraveyardIsNotBoosted() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new TomakulPhoenix());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, phoenix.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(phoenix.getCard()));
        harness.passBothPriorities();

        var exiled = gd.findExiledCard(phoenix.getCard().getId());
        assertThat(exiled).isNotNull();
        assertThat(gqs.getEffectiveCardPower(gd, exiled.card())).isEqualTo(2);
        assertThat(gd.perpetualCardPowerToughnessModifiers).doesNotContainKey(phoenix.getCard().getId());
    }
}
