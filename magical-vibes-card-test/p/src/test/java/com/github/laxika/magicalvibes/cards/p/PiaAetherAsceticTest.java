package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.b.BrindleBoar;
import com.github.laxika.magicalvibes.cards.c.Compost;
import com.github.laxika.magicalvibes.cards.m.MetathranSoldier;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PiaAetherAscetic.class, BrindleBoar.class, Compost.class, MetathranSoldier.class})
class PiaAetherAsceticTest extends BaseCardTest {

    @Test
    @DisplayName("Discarding a card on entry tutors an enchantment card into hand")
    void discardTutorsEnchantment() {
        harness.setLibrary(player1, List.of(new MetathranSoldier(), new Compost(), new MetathranSoldier()));
        castPiaWithExtraCard();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .allMatch(c -> c.hasType(CardType.ENCHANTMENT));
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Brindle Boar");
        assertThat(gd.playerHands.get(player1.getId())).extracting(c -> c.getName()).containsExactly("Compost");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Declining the discard skips the search")
    void declineDoesNotSearch() {
        harness.setLibrary(player1, List.of(new Compost()));
        castPiaWithExtraCard();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).extracting(c -> c.getName()).containsExactly("Brindle Boar");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("With an empty hand there is nothing to discard and no search")
    void emptyHandNoSearch() {
        harness.setLibrary(player1, List.of(new Compost()));
        harness.setHand(player1, List.of(new PiaAetherAscetic()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    private void castPiaWithExtraCard() {
        harness.setHand(player1, List.of(new PiaAetherAscetic(), new BrindleBoar()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities(); // creature resolves, ETB trigger on stack
        harness.passBothPriorities(); // trigger resolves -> may prompt
    }
}
