package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FieryTemper;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnguishedRecollection.class, FieryTemper.class, Forest.class, GrizzlyBears.class, Island.class,
        Ornithopter.class, Shock.class, Spellbook.class})
class AnguishedRecollectionTest extends BaseCardTest {

    @Test
    @DisplayName("Discards a card, then seeks two cards with no shared card type")
    void discardsThenSeeksTwoCardsWithNoSharedCardType() {
        harness.setHand(player1, List.of(new AnguishedRecollection(), new Forest()));
        harness.setLibrary(player1, List.of(new Island(), new GrizzlyBears(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class)).isNotNull();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Grizzly Bears", "Shock");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Island");
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Does not seek when the discard leaves no eligible cards")
    void doesNotSeekWhenNoEligibleCardsRemain() {
        harness.setHand(player1, List.of(new AnguishedRecollection(), new Forest()));
        harness.setLibrary(player1, List.of(new Island()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Island");
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Seeking finishes during the same spell resolution")
    void seekingFinishesDuringSpellResolution() {
        harness.setHand(player1, List.of(new AnguishedRecollection(), new Forest()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Grizzly Bears", "Shock");
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Anguished Recollection");
    }

    @Test
    @DisplayName("Does not seek if there is no card to discard")
    void doesNotSeekWithoutDiscard() {
        harness.setHand(player1, List.of(new AnguishedRecollection()));
        Card bear = new GrizzlyBears();
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(bear, shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bear, shock);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Seeks the only eligible card when fewer than two are available")
    void seeksOnlyEligibleCard() {
        harness.setHand(player1, List.of(new AnguishedRecollection(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Shock");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A card sharing any one of the discarded card's types can't be sought")
    void excludesEveryTypeOfMultiTypeDiscard() {
        castAndDiscard(new Ornithopter(),
                List.of(new GrizzlyBears(), new Spellbook(), new Shock(), new Island()));

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName).containsExactlyInAnyOrder("Shock", "Island");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Grizzly Bears", "Spellbook");
    }

    @Test
    @DisplayName("A library card with several types can't be sought if one of them is the discarded card's type")
    void excludesMultiTypeLibraryCardSharingOneType() {
        castAndDiscard(new GrizzlyBears(), List.of(new Ornithopter(), new Spellbook()));

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Spellbook");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Ornithopter");
    }

    @Test
    @DisplayName("Seeks exactly two cards, which may share a type with each other, when more are eligible")
    void seeksExactlyTwoWhenMoreAreEligible() {
        castAndDiscard(new Forest(), List.of(new Shock(), new Shock(), new Shock()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The types of a card discarded into exile by madness still restrict the seek")
    void readsTypesOfMadnessCardInExile() {
        FieryTemper temper = new FieryTemper();
        castAndDiscard(temper, List.of(new Shock(), new Island(), new GrizzlyBears()));

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(temper);
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName).containsExactlyInAnyOrder("Island", "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Shock");
    }

    private void castAndDiscard(Card discarded, List<Card> library) {
        harness.setHand(player1, List.of(new AnguishedRecollection(), discarded));
        harness.setLibrary(player1, library);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleCardChosen(player1, 0);
    }
}
