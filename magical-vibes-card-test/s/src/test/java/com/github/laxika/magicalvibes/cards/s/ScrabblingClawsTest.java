package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.h.HematiteGolem;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ScrabblingClaws.class, HematiteGolem.class})
class ScrabblingClawsTest extends BaseCardTest {

    @Test
    @DisplayName("Taps to make target player exile card from their graveyard")
    void tapsToMakeTargetPlayerExileCardFromTheirGraveyard() {
        harness.addToBattlefield(player1, new ScrabblingClaws());
        Card card = new HematiteGolem();
        harness.setGraveyard(player2, List.of(card));

        harness.activateAbility(player1, 0, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player2, "Hematite Golem");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(card);
    }

    @Test
    @DisplayName("Sacrifices itself exiles target card and draws")
    void sacrificesItselfExilesTargetCardAndDraws() {
        Card graveyardCard = new HematiteGolem();
        Card libraryCard = new HematiteGolem();
        harness.addToBattlefield(player1, new ScrabblingClaws());
        harness.setGraveyard(player2, List.of(graveyardCard));
        harness.setLibrary(player1, List.of(libraryCard));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 1, List.of(graveyardCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(graveyardCard);
        assertThat(gd.playerHands.get(player1.getId())).contains(libraryCard);
        harness.assertNotOnBattlefield(player1, "Scrabbling Claws");
    }

    @Test
    @DisplayName("Cannot activate sacrifice ability without graveyard target")
    void cannotActivateSacrificeAbilityWithoutGraveyardTarget() {
        harness.addToBattlefield(player1, new ScrabblingClaws());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, 0, 1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Tapping ability can target player with empty graveyard")
    void tappingAbilityCanTargetPlayerWithEmptyGraveyard() {
        Permanent claws = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());

        harness.activateAbility(player1, 0, 0, null, player2.getId());

        assertThat(claws.isTapped()).isTrue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Tapping ability lets target player choose which graveyard card to exile")
    void tappingAbilityLetsTargetPlayerChooseWhichGraveyardCardToExile() {
        Card firstCard = new HematiteGolem();
        Card chosenCard = new HematiteGolem();
        harness.addToBattlefield(player1, new ScrabblingClaws());
        harness.setGraveyard(player2, List.of(firstCard, chosenCard));

        harness.activateAbility(player1, 0, 0, null, player2.getId());
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(chosenCard.getId()));

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(firstCard);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(chosenCard);
    }

    @Test
    @DisplayName("Sacrifice ability pays its mana cost")
    void sacrificeAbilityPaysItsManaCost() {
        Card graveyardCard = new HematiteGolem();
        harness.addToBattlefield(player1, new ScrabblingClaws());
        harness.setGraveyard(player2, List.of(graveyardCard));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 1, List.of(graveyardCard.getId()));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    @Test
    @DisplayName("Sacrifice ability can exile from its controller's graveyard")
    void sacrificeAbilityCanExileFromItsControllersGraveyard() {
        Card graveyardCard = new HematiteGolem();
        harness.addToBattlefield(player1, new ScrabblingClaws());
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 1, List.of(graveyardCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(graveyardCard);
    }

    @Test
    @DisplayName("Sacrifice ability can be activated while tapped and sacrifices before resolution")
    void sacrificeAbilityCanBeActivatedWhileTappedAndSacrificesBeforeResolution() {
        ScrabblingClaws claws = new ScrabblingClaws();
        Card graveyardCard = new HematiteGolem();
        Card libraryCard = new HematiteGolem();
        harness.addToBattlefield(player1, claws);
        harness.setGraveyard(player2, List.of(graveyardCard));
        harness.setLibrary(player1, List.of(libraryCard));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.activateAbilityWithGraveyardTargets(player1, 0, 1, List.of(graveyardCard.getId()));

        harness.assertNotOnBattlefield(player1, "Scrabbling Claws");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(claws);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(graveyardCard);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(graveyardCard);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    @DisplayName("Tapping ability can target its controller")
    void tappingAbilityCanTargetItsController() {
        Card graveyardCard = new HematiteGolem();
        harness.addToBattlefield(player1, new ScrabblingClaws());
        harness.setGraveyard(player1, List.of(graveyardCard));

        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(graveyardCard);
    }

    @Test
    @DisplayName("Sacrifice ability does not draw when its target leaves the graveyard before resolution")
    void sacrificeAbilityDoesNotDrawWhenItsTargetLeavesTheGraveyardBeforeResolution() {
        Card graveyardCard = new HematiteGolem();
        Card libraryCard = new HematiteGolem();
        harness.addToBattlefield(player1, new ScrabblingClaws());
        harness.setGraveyard(player2, List.of(graveyardCard));
        harness.setLibrary(player1, List.of(libraryCard));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 1, List.of(graveyardCard.getId()));
        harness.setGraveyard(player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(graveyardCard);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertNotOnBattlefield(player1, "Scrabbling Claws");
    }
}
