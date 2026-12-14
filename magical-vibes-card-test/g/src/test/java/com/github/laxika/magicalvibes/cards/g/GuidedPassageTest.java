package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.j.JadedResponse;
import com.github.laxika.magicalvibes.cards.y.YavimayaCoast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GuidedPassage.class, GaeasSkyfolk.class, YavimayaCoast.class, JadedResponse.class})
class GuidedPassageTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent chooses a creature, a land, and a noncreature nonland card for the hand")
    void opponentChoosesOneCardOfEachQuality() {
        Card creature = new GaeasSkyfolk();
        Card otherCreature = new GaeasSkyfolk();
        Card land = new YavimayaCoast();
        Card otherLand = new YavimayaCoast();
        Card spell = new JadedResponse();
        Card otherSpell = new JadedResponse();
        castGuidedPassage(List.of(creature, otherCreature, land, otherLand, spell, otherSpell));

        PendingInteraction.MultiGraveyardChoice creatureChoice = choice();
        assertThat(creatureChoice.playerId()).isEqualTo(player2.getId());
        assertThat(creatureChoice.cards()).containsExactly(creature, otherCreature);
        assertThat(creatureChoice.minCount()).isEqualTo(1);
        assertThat(creatureChoice.maxCount()).isEqualTo(1);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(creature.getId())))
                .hasMessageContaining("Not your turn");
        harness.handleMultipleCardsChosen(player2, List.of(otherCreature.getId()));

        PendingInteraction.MultiGraveyardChoice landChoice = choice();
        assertThat(landChoice.playerId()).isEqualTo(player2.getId());
        assertThat(landChoice.cards()).containsExactly(land, otherLand);
        harness.handleMultipleCardsChosen(player2, List.of(land.getId()));

        PendingInteraction.MultiGraveyardChoice spellChoice = choice();
        assertThat(spellChoice.playerId()).isEqualTo(player2.getId());
        assertThat(spellChoice.cards()).containsExactly(spell, otherSpell);
        harness.handleMultipleCardsChosen(player2, List.of(otherSpell.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(otherCreature, land, otherSpell);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(creature, otherLand, spell);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Guided Passage");
    }

    @Test
    @DisplayName("A quality with only one card takes it without asking")
    void loneCardOfAQualityIsTakenUnasked() {
        Card creature = new GaeasSkyfolk();
        Card land = new YavimayaCoast();
        Card spell = new JadedResponse();
        Card otherSpell = new JadedResponse();
        castGuidedPassage(List.of(creature, land, spell, otherSpell));

        PendingInteraction.MultiGraveyardChoice spellChoice = choice();
        assertThat(spellChoice.cards()).containsExactly(spell, otherSpell);
        harness.handleMultipleCardsChosen(player2, List.of(spell.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(creature, land, spell);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(otherSpell);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A quality no revealed card has is skipped")
    void skipsAQualityWithoutCards() {
        Card creature = new GaeasSkyfolk();
        Card land = new YavimayaCoast();
        castGuidedPassage(List.of(creature, land));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(creature, land);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A library of only creatures gives exactly one creature")
    void creatureOnlyLibraryGivesOneCreature() {
        Card chosen = new GaeasSkyfolk();
        Card remaining = new GaeasSkyfolk();
        castGuidedPassage(List.of(chosen, remaining));

        harness.handleMultipleCardsChosen(player2, List.of(chosen.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(chosen);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An empty library resolves without asking")
    void resolvesEmptyLibrary() {
        castGuidedPassage(List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Guided Passage");
    }

    @Test
    @CardUsed(DryadArbor.class)
    @DisplayName("The opponent may choose a land creature card as both the creature and the land card")
    void landCreatureMayStandForBothQualities() {
        Card arbor = new DryadArbor();
        Card land = new YavimayaCoast();
        Card spell = new JadedResponse();
        castGuidedPassage(List.of(arbor, land, spell));

        PendingInteraction.MultiGraveyardChoice landChoice = choice();
        assertThat(landChoice.playerId()).isEqualTo(player2.getId());
        assertThat(landChoice.cards()).containsExactly(arbor, land);
        harness.handleMultipleCardsChosen(player2, List.of(arbor.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(arbor, spell);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(DryadArbor.class)
    @DisplayName("A land creature chosen as the creature is offered again as the land, beside the other lands")
    void landCreatureChosenAsCreatureIsOfferedAgainAsLand() {
        Card arbor = new DryadArbor();
        Card creature = new GaeasSkyfolk();
        Card land = new YavimayaCoast();
        Card spell = new JadedResponse();
        castGuidedPassage(List.of(arbor, creature, land, spell));

        assertThat(choice().cards()).containsExactly(arbor, creature);
        harness.handleMultipleCardsChosen(player2, List.of(arbor.getId()));

        PendingInteraction.MultiGraveyardChoice landChoice = choice();
        assertThat(landChoice.cards()).containsExactly(arbor, land);
        harness.handleMultipleCardsChosen(player2, List.of(arbor.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(arbor, spell);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(creature, land);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(DryadArbor.class)
    @DisplayName("A land creature chosen as the creature still leaves another land to be chosen as the land")
    void landCreatureAsCreatureBesideAnotherLand() {
        Card arbor = new DryadArbor();
        Card creature = new GaeasSkyfolk();
        Card land = new YavimayaCoast();
        Card spell = new JadedResponse();
        castGuidedPassage(List.of(arbor, creature, land, spell));

        harness.handleMultipleCardsChosen(player2, List.of(arbor.getId()));
        harness.handleMultipleCardsChosen(player2, List.of(land.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(arbor, land, spell);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private PendingInteraction.MultiGraveyardChoice choice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }

    private void castGuidedPassage(List<Card> library) {
        harness.setLibrary(player1, library);
        harness.castFromHand(player1, new GuidedPassage(), "{G}{U}{R}");
        harness.passBothPriorities();
    }
}
