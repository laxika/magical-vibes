package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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

@CardUsed({CarnivorousCultivatorEnroot.class, Forest.class, GrizzlyBears.class})
class CarnivorousCultivatorEnrootTest extends BaseCardTest {

    @Test
    @DisplayName("Carnivorous Cultivator enters prepared without a trigger on the stack")
    void entersPrepared() {
        Permanent cultivator = castCultivator();

        assertThat(cultivator.isPrepared()).isTrue();
        assertThat(cultivator.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Enroot offers only land cards and puts the chosen one into the graveyard")
    void enrootPutsLandIntoGraveyard() {
        Permanent cultivator = castCultivator();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Forest()));

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castFromExile(player1, cultivator.getPreparedSpellCardId());
        assertThat(cultivator.isPrepared()).isFalse();
        harness.passBothPriorities();

        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Forest");
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("Combat damage to a player returns target land card from your graveyard to your hand")
    void combatDamageReturnsLand() {
        Forest land = new Forest();
        harness.setGraveyard(player1, List.of(land, new GrizzlyBears()));

        Permanent cultivator = addCreatureReady(player1, new CarnivorousCultivatorEnroot());
        cultivator.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).containsExactly(land);
        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));
        harness.passBothPriorities();

        harness.assertInHand(player1, "Forest");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Combat damage with no land card in your graveyard returns nothing")
    void noLandNoReturn() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        Permanent cultivator = addCreatureReady(player1, new CarnivorousCultivatorEnroot());
        cultivator.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    private Permanent castCultivator() {
        harness.setHand(player1, List.of(new CarnivorousCultivatorEnroot()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Carnivorous Cultivator");
    }
}
