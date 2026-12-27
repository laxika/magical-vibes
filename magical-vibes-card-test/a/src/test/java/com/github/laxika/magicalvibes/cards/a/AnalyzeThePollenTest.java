package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EscapeTunnel;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.n.NervousGardener;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnalyzeThePollen.class, Forest.class, EscapeTunnel.class, NervousGardener.class, Shock.class,
        Twincast.class})
class AnalyzeThePollenTest extends BaseCardTest {

    @Test
    @DisplayName("Without collected evidence, offers only basic lands")
    void withoutEvidenceOffersOnlyBasicLands() {
        setupLibrary();
        cast(List.of());
        harness.passBothPriorities();

        List<Card> offered = librarySearch().params().cards();
        assertThat(offered).extracting(Card::getClass).containsExactly(Forest.class);
    }

    @Test
    @DisplayName("Collected evidence offers creatures and lands")
    void withEvidenceOffersCreaturesAndLands() {
        List<Card> evidence = List.of(new NervousGardener(), new NervousGardener(),
                new NervousGardener(), new NervousGardener());
        harness.setGraveyard(player1, evidence);
        setupLibrary();
        cast(List.of(0, 1, 2, 3));

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrderElementsOf(evidence);

        harness.passBothPriorities();

        assertThat(librarySearch().params().cards()).extracting(Card::getClass)
                .containsExactlyInAnyOrder(Forest.class, EscapeTunnel.class, NervousGardener.class);
    }

    @Test
    @DisplayName("Collected evidence can tutor a creature")
    void withEvidenceCanTutorCreature() {
        List<Card> evidence = List.of(new NervousGardener(), new NervousGardener(),
                new NervousGardener(), new NervousGardener());
        harness.setGraveyard(player1, evidence);
        setupLibrary();
        cast(List.of(0, 1, 2, 3));
        harness.passBothPriorities();

        List<Card> offered = librarySearch().params().cards();
        Card creature = offered.stream()
                .filter(card -> card instanceof NervousGardener)
                .findFirst()
                .orElseThrow();
        int creatureIndex = offered.indexOf(creature);
        harness.handleCardChosen(player1, creatureIndex);

        assertThat(gd.playerHands.get(player1.getId())).contains(creature);
    }

    @Test
    @DisplayName("Without evidence, the chosen basic land is revealed, put into hand and the library shuffled")
    void withoutEvidencePutsRevealedBasicLandIntoHand() {
        Forest land = new Forest();
        harness.setLibrary(player1, List.of(land, new Shock()));
        cast(List.of());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(land).hasSize(1);
        assertThat(gd.gameLog).anySatisfy(entry ->
                assertThat(entry.plainText()).contains("reveals Forest"));
        assertThat(gd.gameLog).anySatisfy(entry ->
                assertThat(entry.plainText()).contains("shuffles their library."));
    }

    @Test
    @DisplayName("Collected evidence can tutor a nonbasic land")
    void withEvidenceCanTutorNonbasicLand() {
        EscapeTunnel land = new EscapeTunnel();
        harness.setGraveyard(player1, List.of(new NervousGardener(), new NervousGardener(),
                new NervousGardener(), new NervousGardener()));
        harness.setLibrary(player1, List.of(land, new Shock()));
        cast(List.of(0, 1, 2, 3));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(land).hasSize(1);
        assertThat(gd.gameLog).anySatisfy(entry ->
                assertThat(entry.plainText()).contains("reveals Escape Tunnel"));
    }

    @Test
    @DisplayName("Collecting evidence can be declined even with enough cards in the graveyard")
    void canDeclineEvidenceEvenWhenEnoughIsAvailable() {
        List<Card> evidence = List.of(new NervousGardener(), new NervousGardener(),
                new NervousGardener(), new NervousGardener());
        harness.setGraveyard(player1, evidence);
        setupLibrary();
        cast(List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(evidence);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(librarySearch().params().cards()).extracting(Card::getClass)
                .containsExactly(Forest.class);
    }

    @Test
    @DisplayName("Evidence can exceed 8 and include noncreature cards and cards with mana value 0")
    void canCollectMoreThanEightIncludingNoncreaturesAndZeroManaValueCards() {
        List<Card> evidence = List.of(new NervousGardener(), new NervousGardener(),
                new NervousGardener(), new NervousGardener(), new Shock(), new Forest());
        harness.setGraveyard(player1, evidence);
        setupLibrary();
        cast(List.of(0, 1, 2, 3, 4, 5));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrderElementsOf(evidence);
        assertThat(librarySearch().params().cards()).extracting(Card::getClass)
                .containsExactlyInAnyOrder(Forest.class, EscapeTunnel.class, NervousGardener.class);
    }

    @Test
    @DisplayName("Evidence with total mana value 7 can't be collected")
    void cannotCollectLessThanEight() {
        List<Card> evidence = List.of(new NervousGardener(), new NervousGardener(),
                new NervousGardener(), new Shock());
        harness.setGraveyard(player1, evidence);

        assertThatThrownBy(() -> cast(List.of(0, 1, 2, 3)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(evidence);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The same graveyard card can't be counted more than once as evidence")
    void cannotCountTheSameEvidenceCardRepeatedly() {
        NervousGardener evidence = new NervousGardener();
        harness.setGraveyard(player1, List.of(evidence));

        assertThatThrownBy(() -> cast(List.of(0, 0, 0, 0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(evidence);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The search can fail to find even when a basic land is available")
    void canFailToFindEvenWhenBasicLandIsAvailable() {
        Forest land = new Forest();
        harness.setLibrary(player1, List.of(land));
        cast(List.of());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.gameLog).anySatisfy(entry ->
                assertThat(entry.plainText()).contains("shuffles their library."));
        harness.assertInGraveyard(player1, "Analyze the Pollen");
    }

    @Test
    @DisplayName("Without evidence, finds nothing when the library has no basic land")
    void resolvesWithoutFindingWhenLibraryHasNoBasicLand() {
        EscapeTunnel land = new EscapeTunnel();
        NervousGardener creature = new NervousGardener();
        harness.setLibrary(player1, List.of(land, creature));
        cast(List.of());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(land, creature);
        harness.assertInGraveyard(player1, "Analyze the Pollen");
    }

    @Test
    @DisplayName("A copy of the spell cast with evidence collected also searches for a creature or land card")
    void copyKeepsCollectedEvidence() {
        harness.setGraveyard(player1, List.of(new NervousGardener(), new NervousGardener(),
                new NervousGardener(), new NervousGardener()));
        copyWithTwincast(List.of(0, 1, 2, 3));

        assertThat(librarySearch().params().cards()).extracting(Card::getClass)
                .containsExactlyInAnyOrder(Forest.class, EscapeTunnel.class, NervousGardener.class);
    }

    @Test
    @DisplayName("A copy of the spell cast without collecting evidence searches only for a basic land card")
    void copyWithoutCollectedEvidenceFindsOnlyBasicLands() {
        copyWithTwincast(List.of());

        assertThat(librarySearch().params().cards()).extracting(Card::getClass)
                .containsExactly(Forest.class);
    }

    /** Player 1 casts the spell, player 2 copies it with Twincast and the copy starts searching player 2's library. */
    private void copyWithTwincast(List<Integer> evidenceIndices) {
        harness.setLibrary(player2, List.of(new Forest(), new EscapeTunnel(), new NervousGardener(), new Shock()));
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        cast(evidenceIndices);
        Card original = gd.stack.getLast().getCard();
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, original.getId());
        harness.passBothPriorities();
    }

    private void cast(List<Integer> evidenceIndices) {
        harness.setHand(player1, List.of(new AnalyzeThePollen()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.getGameService().playCard(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.graveyardCards(CostKey.additional(0), evidenceIndices)).build());
    }

    private void setupLibrary() {
        harness.setLibrary(player1, List.of(new Forest(), new EscapeTunnel(), new NervousGardener(), new Shock()));
    }

    private PendingInteraction.LibrarySearch librarySearch() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
    }
}
