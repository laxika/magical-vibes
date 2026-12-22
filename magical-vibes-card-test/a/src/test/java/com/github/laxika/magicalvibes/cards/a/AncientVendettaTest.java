package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AncientVendetta.class, Swamp.class, PsychogenicProbe.class})
class AncientVendettaTest extends BaseCardTest {

    @Test
    @DisplayName("Can't target its own caster")
    void cannotTargetYourself() {
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    @Test
    @DisplayName("Exiles at most four cards with the chosen name from the graveyard, hand, and library combined")
    void exilesUpToFourNamedCardsAcrossAllThreeZones() {
        Card swamp1 = new Swamp();
        Card swamp2 = new Swamp();
        Card swamp3 = new Swamp();
        Card swamp4 = new Swamp();
        Card swamp5 = new Swamp();

        harness.setHand(player2, List.of(swamp1, swamp2));
        harness.setGraveyard(player2, List.of(swamp3));
        harness.setLibrary(player2, List.of(swamp4, swamp5));

        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Swamp");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiZoneExileChoice.class)).isNotNull();
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(swamp1.getId(), swamp2.getId(), swamp3.getId(), swamp4.getId(), swamp5.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Choose at most 4 cards");

        harness.handleMultipleCardsChosen(player1,
                List.of(swamp1.getId(), swamp2.getId(), swamp3.getId(), swamp4.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).filteredOn(c -> c.getName().equals("Swamp"))
                .hasSize(4);
        assertThat(gd.playerHands.get(player2.getId())).noneMatch(c -> c.getName().equals("Swamp"));
        assertThat(gd.playerGraveyards.get(player2.getId())).noneMatch(c -> c.getName().equals("Swamp"));
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(swamp5);
    }

    @Test
    @DisplayName("May leave matching cards behind and doesn't touch the battlefield or the caster's own cards")
    void canChooseFewerThanFourAndLeavesOtherZonesUntouched() {
        Card selected = new Swamp();
        Card unselected = new Swamp();
        Card unrelated = new AncientVendetta();
        Card ownCard = new Swamp();
        harness.setHand(player1, List.of(new AncientVendetta(), ownCard));
        harness.setHand(player2, List.of(selected, unrelated));
        harness.setGraveyard(player2, List.of(unselected));
        harness.setLibrary(player2, List.of());
        harness.addToBattlefield(player2, new Swamp());
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Swamp");
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(selected);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(unrelated);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(unselected);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownCard);
        harness.assertOnBattlefield(player2, "Swamp");
    }

    @Test
    @DisplayName("The opponent still shuffles when no matching card is chosen")
    void choosingZeroStillTriggersShuffleAbilities() {
        Card matching = new Swamp();
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.setHand(player2, List.of(matching));
        harness.setLibrary(player2, List.of(new Swamp()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Swamp");
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(matching);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The opponent shuffles once after a matching card is exiled from their hand")
    void exilingMatchingCardsStillTriggersShuffleAbilities() {
        Card matching = new Swamp();
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.setHand(player2, List.of(matching));
        harness.setLibrary(player2, List.of(new Swamp()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Swamp");
        harness.handleMultipleCardsChosen(player1, List.of(matching.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(matching);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The opponent still shuffles when they have no card with the chosen name")
    void namingAbsentCardStillTriggersShuffleAbilities() {
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.setHand(player2, List.of());
        harness.setGraveyard(player2, List.of());
        harness.setLibrary(player2, List.of(new Swamp()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Ancient Vendetta");
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The caster looks at the whole hand, graveyard, and library even when nothing has the chosen name")
    void searcherSeesEverySearchedCardWithoutMatches() {
        Card inHand = new Swamp();
        Card inGraveyard = new Swamp();
        Card inLibrary = new Swamp();
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.setHand(player2, List.of(inHand));
        harness.setGraveyard(player2, List.of(inGraveyard));
        harness.setLibrary(player2, List.of(inLibrary));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Ancient Vendetta");

        assertThat(harness.promptCardIds(player1))
                .containsExactlyInAnyOrder(inHand.getId(), inGraveyard.getId(), inLibrary.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(inHand.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({AvenMindcensor.class})
    @DisplayName("With an opposing Aven Mindcensor only the top four library cards are searched")
    void avenMindcensorLimitsOnlyTheLibrarySearch() {
        Card inHand = new Swamp();
        Card fourth = new Swamp();
        Card fifth = new Swamp();
        harness.addToBattlefield(player2, new AvenMindcensor());
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.setHand(player2, List.of(inHand));
        harness.setLibrary(player2, List.of(new PsychogenicProbe(), new PsychogenicProbe(),
                new PsychogenicProbe(), fourth, fifth));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Swamp");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiZoneExileChoice.class).validCardIds())
                .containsExactlyInAnyOrder(inHand.getId(), fourth.getId());
        harness.handleMultipleCardsChosen(player1, List.of(inHand.getId(), fourth.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactlyInAnyOrder(inHand, fourth);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(4).contains(fifth);
    }

    @Test
    @CardUsed({LeoninArbiter.class})
    @DisplayName("When the library can't be searched, the hand and graveyard still are and the opponent still shuffles")
    void unsearchableLibraryStillSearchesOtherZonesAndShuffles() {
        Card inHand = new Swamp();
        Card inGraveyard = new Swamp();
        Card inLibrary = new Swamp();
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.setHand(player2, List.of(inHand));
        harness.setGraveyard(player2, List.of(inGraveyard));
        harness.setLibrary(player2, List.of(inLibrary));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player1, "Swamp");

        assertThat(harness.promptCardIds(player1))
                .containsExactlyInAnyOrder(inHand.getId(), inGraveyard.getId());
        harness.handleMultipleCardsChosen(player1, List.of(inHand.getId(), inGraveyard.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactlyInAnyOrder(inHand, inGraveyard);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(inLibrary);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Rejects a name that no card has")
    void rejectsNamesThatAreNotOracleCardNames() {
        harness.setHand(player1, List.of(new AncientVendetta()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThatThrownBy(() -> harness.handleListChoice(player1, "This is not an Oracle card name"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
