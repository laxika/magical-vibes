package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.o.OmnipresentImpostor;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MagnifyingGlass;
import com.github.laxika.magicalvibes.cards.t.ThinkingCap;
import com.github.laxika.magicalvibes.cards.w.WeatheredRunestone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgencyOutfitter.class, MagnifyingGlass.class, ThinkingCap.class, Forest.class, Island.class,
        WeatheredRunestone.class,
        OmnipresentImpostor.class,
        OppositionAgent.class})
class AgencyOutfitterTest extends BaseCardTest {

    @Test
    @DisplayName("Without searching the library, both named cards are taken from the graveyard and hand")
    void findsNamedCardsInGraveyardAndHand() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        harness.setGraveyard(player1, List.of(glass));
        harness.setHand(player1, List.of(new AgencyOutfitter(), cap));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleCardFound(player1, glass);
        harness.handleCardFound(player1, cap);

        harness.assertOnBattlefield(player1, "Magnifying Glass");
        harness.assertOnBattlefield(player1, "Thinking Cap");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Searching the library finds both named cards there")
    void findsNamedCardsInLibrary() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        harness.setLibrary(player1, List.of(glass, cap));
        harness.setHand(player1, List.of(new AgencyOutfitter()));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, glass);
        harness.handleCardFound(player1, cap);

        assertThat(findPermanents(player1, "Magnifying Glass")).hasSize(1);
        assertThat(findPermanents(player1, "Thinking Cap")).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining the may ability does not search")
    void decliningSearchDoesNothing() {
        harness.setGraveyard(player1, List.of(new MagnifyingGlass()));
        harness.setHand(player1, List.of(new AgencyOutfitter(), new ThinkingCap()));
        castAgencyOutfitter();

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(findPermanents(player1, "Magnifying Glass")).isEmpty();
        assertThat(findPermanents(player1, "Thinking Cap")).isEmpty();
        harness.assertInGraveyard(player1, "Magnifying Glass");
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Thinking Cap");
    }

    @Test
    @DisplayName("At most one card of each name is taken")
    void takesOneCardOfEachName() {
        MagnifyingGlass first = new MagnifyingGlass();
        MagnifyingGlass second = new MagnifyingGlass();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new AgencyOutfitter()));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(offered()).containsExactly(first, second);
        harness.handleCardFound(player1, second);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Magnifying Glass")).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first);
    }

    @Test
    @DisplayName("The controller may find Thinking Cap without finding Magnifying Glass")
    void canFailToFindMagnifyingGlassAndFindThinkingCap() {
        ThinkingCap cap = new ThinkingCap();
        harness.setLibrary(player1, List.of(new MagnifyingGlass(), cap));
        harness.setHand(player1, List.of(new AgencyOutfitter()));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, -1);
        harness.handleCardFound(player1, cap);

        assertThat(findPermanents(player1, "Magnifying Glass")).isEmpty();
        harness.assertOnBattlefield(player1, "Thinking Cap");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Magnifying Glass");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A named card in hand may be left there")
    void handMatchMayBeLeftInHand() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        harness.setGraveyard(player1, List.of(glass));
        harness.setHand(player1, List.of(new AgencyOutfitter(), cap));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleCardFound(player1, glass);
        harness.handleCardChosen(player1, -1);

        harness.assertOnBattlefield(player1, "Magnifying Glass");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(cap);
    }

    @Test
    @DisplayName("Not searching the library leaves it unsearched and in its order, even with a named card in it")
    void libraryLeftUnsearched() {
        ThinkingCap cap = new ThinkingCap();
        List<Card> library = List.of(new Forest(), cap, new Island(), new Forest(), new Island());
        harness.setLibrary(player1, library);
        harness.setGraveyard(player1, List.of(new MagnifyingGlass()));
        harness.setHand(player1, List.of(new AgencyOutfitter()));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(library);
        assertThat(findPermanents(player1, "Thinking Cap")).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Searching with neither named card available completes without moving other cards")
    void noNamedCardsAvailable() {
        harness.setLibrary(player1, List.of(new AgencyOutfitter()));
        harness.setGraveyard(player1, List.of(new AgencyOutfitter()));
        harness.setHand(player1, List.of(new AgencyOutfitter()));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(findPermanents(player1, "Agency Outfitter")).hasSize(1);
        harness.assertInGraveyard(player1, "Agency Outfitter");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("One card can be taken from the hand and the other from the searched library")
    void combinesHandAndLibrary() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest, cap));
        harness.setHand(player1, List.of(new AgencyOutfitter(), glass));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, glass);
        harness.handleCardFound(player1, cap);

        harness.assertOnBattlefield(player1, "Magnifying Glass");
        harness.assertOnBattlefield(player1, "Thinking Cap");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
    }

    @Test
    @DisplayName("With Weathered Runestone on the battlefield, a named card in the graveyard can't be put onto the battlefield but one in hand can")
    void runestoneStopsGraveyardCard() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        harness.addToBattlefield(player2, new WeatheredRunestone());
        harness.setGraveyard(player1, List.of(glass));
        harness.setHand(player1, List.of(new AgencyOutfitter(), cap));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleCardFound(player1, cap);

        harness.assertOnBattlefield(player1, "Thinking Cap");
        harness.assertNotOnBattlefield(player1, "Magnifying Glass");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(glass);
    }

    @Test
    @DisplayName("With Weathered Runestone on the battlefield, a named card in the library can't be chosen but one in hand can")
    void runestoneStopsLibraryCard() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        harness.addToBattlefield(player2, new WeatheredRunestone());
        harness.setLibrary(player1, List.of(cap));
        harness.setHand(player1, List.of(new AgencyOutfitter(), glass));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(offered()).containsExactly(glass);
        harness.handleCardFound(player1, glass);

        harness.assertOnBattlefield(player1, "Magnifying Glass");
        harness.assertNotOnBattlefield(player1, "Thinking Cap");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(cap);
    }

    @Test
    @DisplayName("Cards found in two zones enter together, once the search is over")
    void bothCardsEnterTogether() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        harness.setGraveyard(player1, List.of(glass, new Forest()));
        harness.setHand(player1, List.of(new AgencyOutfitter(), cap));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();
        harness.handleMayAbilityChosen(player1, false);

        harness.handleCardFound(player1, glass);
        harness.assertNotOnBattlefield(player1, "Magnifying Glass");
        harness.handleCardFound(player1, cap);

        harness.assertOnBattlefield(player1, "Magnifying Glass");
        harness.assertOnBattlefield(player1, "Thinking Cap");
    }

    @Test
    @DisplayName("Omnipresent Impostor in the library can be found in place of a Magnifying Glass, with a Thinking Cap found too")
    void cardWithAllNamesStandsForOne() {
        Card impostor = new OmnipresentImpostor();
        ThinkingCap cap = new ThinkingCap();
        harness.setLibrary(player1, List.of(impostor, cap));
        harness.setHand(player1, List.of(new AgencyOutfitter()));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();
        harness.handleMayAbilityChosen(player1, true);

        harness.handleCardFound(player1, impostor);
        harness.handleCardFound(player1, cap);

        harness.assertOnBattlefield(player1, "Omnipresent Impostor");
        harness.assertOnBattlefield(player1, "Thinking Cap");
    }

    @Test
    @DisplayName("Under an opponent's Opposition Agent both finds are exiled for its controller, whatever zone they were in")
    void oppositionAgentExilesBothFinds() {
        MagnifyingGlass glass = new MagnifyingGlass();
        ThinkingCap cap = new ThinkingCap();
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.setGraveyard(player1, List.of(glass));
        harness.setLibrary(player1, List.of(cap));
        harness.setHand(player1, List.of(new AgencyOutfitter()));
        castAgencyOutfitter();
        resolveEnterTriggerAndAcceptSearch();
        harness.handleMayAbilityChosen(player1, true);

        harness.handleCardFound(player2, glass);
        harness.handleCardFound(player2, cap);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(glass, cap);
        assertThat(ExilePlayPermissions.holder(gd, glass.getId())).isEqualTo(player2.getId());
        assertThat(ExilePlayPermissions.holder(gd, cap.getId())).isEqualTo(player2.getId());
        harness.assertNotOnBattlefield(player1, "Magnifying Glass");
        harness.assertNotOnBattlefield(player1, "Thinking Cap");
    }

    private List<Card> offered() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
    }

    private void castAgencyOutfitter() {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
    }

    private void resolveEnterTriggerAndAcceptSearch() {
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MaySearchLibraryChoice.class);
    }
}
