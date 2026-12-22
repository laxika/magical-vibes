package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GideonBlackblade;
import com.github.laxika.magicalvibes.cards.g.GristTheHungerTide;
import com.github.laxika.magicalvibes.cards.c.CharmedStray;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AidTheFallen.class, CharmedStray.class, GideonBlackblade.class, GristTheHungerTide.class})
class AidTheFallenTest extends BaseCardTest {

    @Test
    @DisplayName("Creature mode returns a creature card to hand")
    void creatureModeReturnsCreature() {
        Card creature = new CharmedStray();
        Card planeswalker = new GideonBlackblade();
        harness.setGraveyard(player1, List.of(creature, planeswalker));
        castAidTheFallen(0);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(creature.getId());
        harness.handleMultipleCardsChosen(player1, new ArrayList<>(choice.validCardIds()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Charmed Stray");
        harness.assertInGraveyard(player1, "Gideon Blackblade");
    }

    @Test
    @DisplayName("Planeswalker mode returns a planeswalker card to hand")
    void planeswalkerModeReturnsPlaneswalker() {
        Card creature = new CharmedStray();
        Card planeswalker = new GideonBlackblade();
        harness.setGraveyard(player1, List.of(creature, planeswalker));
        castAidTheFallen(1);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(planeswalker.getId());
        harness.handleMultipleCardsChosen(player1, new ArrayList<>(choice.validCardIds()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Gideon Blackblade");
        harness.assertInGraveyard(player1, "Charmed Stray");
    }

    @Test
    @DisplayName("Both mode returns one creature and one planeswalker")
    void bothModeReturnsBothCards() {
        Card creature = new CharmedStray();
        Card planeswalker = new GideonBlackblade();
        harness.setGraveyard(player1, List.of(creature, planeswalker));
        castAidTheFallen(2);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(creature.getId(), planeswalker.getId());
        assertThat(choice.maxCount()).isEqualTo(2);
        harness.handleMultipleCardsChosen(player1, new ArrayList<>(choice.validCardIds()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Charmed Stray");
        harness.assertInHand(player1, "Gideon Blackblade");
    }

    @Test
    @DisplayName("Both mode excludes cards that are neither creatures nor planeswalkers")
    void bothModeExcludesOtherCards() {
        Card creature = new CharmedStray();
        Card planeswalker = new GideonBlackblade();
        Card spell = new AidTheFallen();
        harness.setGraveyard(player1, List.of(creature, planeswalker, spell));
        castAidTheFallen(2);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(creature.getId(), planeswalker.getId());
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId(), planeswalker.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Charmed Stray");
        harness.assertInHand(player1, "Gideon Blackblade");
        harness.assertInGraveyard(player1, "Aid the Fallen");
    }

    @Test
    @DisplayName("Both modes can't target two creature cards")
    void bothModeRejectsTwoCreatures() {
        Card first = new CharmedStray();
        Card second = new CharmedStray();
        Card planeswalker = new GideonBlackblade();
        harness.setGraveyard(player1, List.of(first, second, planeswalker));
        castAidTheFallen(2);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Both modes can't target two planeswalker cards")
    void bothModeRejectsTwoPlaneswalkers() {
        Card creature = new CharmedStray();
        Card first = new GideonBlackblade();
        Card second = new GideonBlackblade();
        harness.setGraveyard(player1, List.of(creature, first, second));
        castAidTheFallen(2);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Creature mode requires choosing a target")
    void creatureModeRequiresATarget() {
        harness.setGraveyard(player1, List.of(new CharmedStray()));
        castAidTheFallen(0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Planeswalker mode requires choosing a target")
    void planeswalkerModeRequiresATarget() {
        harness.setGraveyard(player1, List.of(new GideonBlackblade()));
        castAidTheFallen(1);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Both modes require a creature target and a planeswalker target")
    void bothModeRequiresBothTargets() {
        Card creature = new CharmedStray();
        harness.setGraveyard(player1, List.of(creature, new GideonBlackblade()));
        castAidTheFallen(2);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Creature mode can't target a card in an opponent's graveyard")
    void creatureModeExcludesOpponentsGraveyard() {
        Card ownCreature = new CharmedStray();
        Card opponentsCreature = new CharmedStray();
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opponentsCreature));
        castAidTheFallen(0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(opponentsCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Charmed Stray");
        harness.assertInGraveyard(player2, "Charmed Stray");
    }

    @Test
    @DisplayName("Both modes still return the remaining target when the other left the graveyard")
    void bothModeReturnsRemainingLegalTarget() {
        Card creature = new CharmedStray();
        Card planeswalker = new GideonBlackblade();
        harness.setGraveyard(player1, List.of(creature, planeswalker));
        castAidTheFallen(2);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId(), planeswalker.getId()));
        harness.setGraveyard(player1, List.of(planeswalker));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Gideon Blackblade");
        harness.assertNotInHand(player1, "Charmed Stray");
        harness.assertInGraveyard(player1, "Aid the Fallen");
    }

    @Test
    @DisplayName("Both modes can't be chosen without a planeswalker card in the graveyard")
    void bothModeIsIllegalWithoutPlaneswalker() {
        harness.setGraveyard(player1, List.of(new CharmedStray(), new CharmedStray()));

        assertThatThrownBy(() -> castAidTheFallen(2)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Creature mode can't be chosen without a creature card in the graveyard")
    void creatureModeIsIllegalWithoutCreature() {
        harness.setGraveyard(player1, List.of(new GideonBlackblade()));

        assertThatThrownBy(() -> castAidTheFallen(0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Planeswalker mode can't be chosen without a planeswalker card in the graveyard")
    void planeswalkerModeIsIllegalWithoutPlaneswalker() {
        harness.setGraveyard(player1, List.of(new CharmedStray()));

        assertThatThrownBy(() -> castAidTheFallen(1)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Both modes can target the same card when it is a creature and a planeswalker")
    void bothModeCanTargetTheSameCardTwice() {
        Card grist = new GristTheHungerTide();
        harness.setGraveyard(player1, List.of(grist));
        castAidTheFallen(2);
        harness.handleMultipleCardsChosen(player1, List.of(grist.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grist, the Hunger Tide");
    }

    @Test
    @DisplayName("Both modes can target Grist as the creature card alongside another planeswalker card")
    void bothModeAcceptsGristAsTheCreature() {
        Card grist = new GristTheHungerTide();
        Card planeswalker = new GideonBlackblade();
        harness.setGraveyard(player1, List.of(grist, planeswalker));
        castAidTheFallen(2);
        harness.handleMultipleCardsChosen(player1, List.of(grist.getId(), planeswalker.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grist, the Hunger Tide");
        harness.assertInHand(player1, "Gideon Blackblade");
    }

    @Test
    @DisplayName("Both modes can target Grist as the planeswalker card alongside another creature card")
    void bothModeAcceptsGristAsThePlaneswalker() {
        Card creature = new CharmedStray();
        Card grist = new GristTheHungerTide();
        harness.setGraveyard(player1, List.of(creature, grist));
        castAidTheFallen(2);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId(), grist.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Charmed Stray");
        harness.assertInHand(player1, "Grist, the Hunger Tide");
    }

    private void castAidTheFallen(int mode) {
        harness.setHand(player1, List.of(new AidTheFallen()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castSorcery(player1, 0, mode);
    }
}
