package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AangAirNomad;
import com.github.laxika.magicalvibes.cards.a.AardvarkSloth;
import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.p.PanglacialWurm;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TaleOfMomo.class, AangAirNomad.class, Plains.class, AardvarkSloth.class,
        PsychogenicProbe.class, OppositionAgent.class})
class TaleOfMomoTest extends BaseCardTest {

    @Test
    @DisplayName("Searches the library and graveyard for an Ally creature")
    void searchesForAllyCreature() {
        Card libraryAlly = new AangAirNomad();
        Card graveyardAlly = new AangAirNomad();
        Card libraryNonAlly = new AardvarkSloth();
        Card graveyardNonAlly = new AardvarkSloth();
        harness.setLibrary(player1, List.of(libraryAlly, libraryNonAlly));
        harness.setGraveyard(player1, List.of(graveyardAlly, graveyardNonAlly));
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice.params().cards()).containsExactly(libraryAlly, graveyardAlly);

        harness.handleCardFound(player1, graveyardAlly);

        harness.assertInHand(player1, "Aang, Air Nomad");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(graveyardAlly);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(libraryAlly, libraryNonAlly);
    }

    @Test
    @DisplayName("Costs two less after a creature leaves under your control")
    void costsTwoLessAfterCreatureLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AardvarkSloth());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, creature));
        harness.setLibrary(player1, List.of(new AangAirNomad()));
        harness.castFromHand(player1, new TaleOfMomo(), "{W}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class))
                .isNotNull();
    }

    @Test
    @DisplayName("A creature dying under your control enables the discount")
    void costsOnlyWhiteAfterCreatureDies() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AardvarkSloth());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, creature));
        harness.setLibrary(player1, List.of(new AangAirNomad()));

        harness.castFromHand(player1, new TaleOfMomo(), "{W}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class))
                .isNotNull();
        harness.assertInGraveyard(player1, "Aardvark Sloth");
    }

    @Test
    @DisplayName("A creature being exiled under your control enables the discount")
    void costsOnlyWhiteAfterCreatureIsExiled() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AardvarkSloth());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, creature));
        harness.setLibrary(player1, List.of(new AangAirNomad()));

        harness.castFromHand(player1, new TaleOfMomo(), "{W}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class))
                .isNotNull();
        harness.assertNotOnBattlefield(player1, "Aardvark Sloth");
        harness.assertNotInGraveyard(player1, "Aardvark Sloth");
    }

    @Test
    @DisplayName("Does not reduce the cost after only a land leaves")
    void doesNotReduceCostAfterLandLeaves() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, land));
        harness.setHand(player1, List.of(new TaleOfMomo()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does not reduce the cost after an opponent's creature leaves")
    void doesNotReduceCostAfterOpponentsCreatureLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AardvarkSloth());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, creature));
        harness.setHand(player1, List.of(new TaleOfMomo()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An Ally found in the library is revealed, put into hand, and the library is shuffled")
    @CardUsed({PsychogenicProbe.class})
    void takesLibraryAllyAndShuffles() {
        Card ally = new AangAirNomad();
        Card land = new Plains();
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(ally, land));
        harness.setGraveyard(player1, List.of());
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, ally);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ally);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.gameLog).anyMatch(log -> log.plainText().contains("reveals Aang, Air Nomad"));
        harness.assertInGraveyard(player1, "Tale of Momo");
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Searching only the graveyard does not shuffle the library or trigger Probe")
    @CardUsed({PsychogenicProbe.class})
    void graveyardOnlySearchDoesNotShuffle() {
        Card ally = new AangAirNomad();
        Card land = new Plains();
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(land));
        harness.setGraveyard(player1, List.of(ally));
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ally);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        harness.assertNotInGraveyard(player1, "Aang, Air Nomad");
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("A library search may fail to find a matching Ally but still shuffles")
    @CardUsed({PsychogenicProbe.class})
    void mayFailToFindInLibrary() {
        Card ally = new AangAirNomad();
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(ally));
        harness.setGraveyard(player1, List.of());
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ally);
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Under an opponent's Opposition Agent, an Ally found in the graveyard with the library is exiled too")
    @CardUsed({OppositionAgent.class})
    void oppositionAgentExilesAGraveyardFind() {
        Card ally = new AangAirNomad();
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.setLibrary(player1, List.of(new Plains()));
        harness.setGraveyard(player1, List.of(ally));
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player2, ally);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ally);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(ally);
        assertThat(ExilePlayPermissions.holder(gd, ally.getId())).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Without the library, an opponent's Opposition Agent doesn't control the search")
    @CardUsed({OppositionAgent.class})
    void oppositionAgentDoesNotControlAGraveyardOnlySearch() {
        Card ally = new AangAirNomad();
        Card otherAlly = new AangAirNomad();
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.setLibrary(player1, List.of(new Plains()));
        harness.setGraveyard(player1, List.of(ally, otherAlly));
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player1.getId());
        harness.handleCardFound(player1, ally);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ally);
    }

    @Test
    @DisplayName("An opponent's Opposition Agent controls the library search and exiles the found Ally")
    @CardUsed({OppositionAgent.class})
    void oppositionAgentControlsLibrarySearch() {
        Card ally = new AangAirNomad();
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.setLibrary(player1, List.of(ally));
        harness.setGraveyard(player1, List.of());
        castWithFullCost();

        // The searcher chooses the zones before the search; the Agent's controller then controls the search.
        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player2.getId());
        harness.handleCardFound(player2, ally);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ally);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(ally);
        assertThat(ExilePlayPermissions.holder(gd, ally.getId())).isEqualTo(player2.getId());
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).contains(ally.getId());
    }

    @Test
    @DisplayName("Searching the library without an Ally anywhere shows nothing to pick, but shuffles")
    @CardUsed({PsychogenicProbe.class})
    void findingNothingStillShuffles() {
        Card land = new Plains();
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(land));
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Under an unpaid Leonin Arbiter only the graveyard is searched, unasked, and nothing is shuffled")
    @CardUsed({LeoninArbiter.class, PsychogenicProbe.class})
    void unpaidArbiterLeavesTheGraveyard() {
        Card ally = new AangAirNomad();
        Card libraryAlly = new AangAirNomad();
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player1, List.of(libraryAlly));
        harness.setGraveyard(player1, List.of(ally));
        castWithFullCost();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ally);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryAlly);
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Aven Mindcensor limits the search to the top four cards of the library, not of the graveyard")
    @CardUsed({AvenMindcensor.class})
    void mindcensorLimitsOnlyTheLibrary() {
        Card topAlly = new AangAirNomad();
        List<Card> graveyard = List.of(new AangAirNomad(), new AangAirNomad(), new AangAirNomad(), new AangAirNomad(),
                new AangAirNomad());
        harness.addToBattlefield(player2, new AvenMindcensor());
        harness.setLibrary(player1, List.of(new Plains(), new Plains(), new Plains(), topAlly, new AangAirNomad()));
        harness.setGraveyard(player1, graveyard);
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .contains(topAlly).containsAll(graveyard).hasSize(6);
    }

    @Test
    @DisplayName("Panglacial Wurm can be cast while the library is searched too, and isn't seen without the library")
    @CardUsed({PanglacialWurm.class})
    void panglacialWurmIsCastableOnlyWithTheLibrary() {
        Card wurm = new PanglacialWurm();
        List<Card> allies = List.of(new AangAirNomad(), new AangAirNomad());
        harness.setLibrary(player1, List.of(wurm));
        harness.setGraveyard(player1, allies);
        castWithFullCost();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .contains(wurm);
        harness.handleCardFound(player1, allies.getFirst());

        List<Card> otherAllies = List.of(new AangAirNomad(), new AangAirNomad());
        harness.setGraveyard(player1, otherAllies);
        castWithFullCost();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactlyElementsOf(otherAllies);
    }

    @Test
    @DisplayName("Search excludes lands, non-Allies, and opposing zones")
    void excludesNoncreaturesAndOpponentsCards() {
        Card ally = new AangAirNomad();
        Card libraryLand = new Plains();
        Card graveyardLand = new Plains();
        Card nonAlly = new AardvarkSloth();
        Card opposingLibraryAlly = new AangAirNomad();
        Card opposingGraveyardAlly = new AangAirNomad();
        harness.setLibrary(player1, List.of(libraryLand, nonAlly, ally));
        harness.setGraveyard(player1, List.of(graveyardLand));
        harness.setLibrary(player2, List.of(opposingLibraryAlly));
        harness.setGraveyard(player2, List.of(opposingGraveyardAlly));
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice.params().cards()).containsExactly(ally);
        harness.handleCardFound(player1, ally);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ally);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposingLibraryAlly);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposingGraveyardAlly);
    }

    @Test
    @DisplayName("The combined search can take only one Ally total")
    void cannotTakeOneAllyFromEachZone() {
        Card libraryAlly = new AangAirNomad();
        Card graveyardAlly = new AangAirNomad();
        harness.setLibrary(player1, List.of(libraryAlly));
        harness.setGraveyard(player1, List.of(graveyardAlly));
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardFound(player1, libraryAlly);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(libraryAlly);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardAlly);
    }

    @Test
    @DisplayName("The spell resolves without a selection when both search zones are empty")
    void resolvesWithEmptySearchZones() {
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of());
        castWithFullCost();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Tale of Momo");
    }

    @Test
    @DisplayName("Multiple creatures leaving never reduce the white mana requirement")
    void multipleDeparturesDoNotRemoveWhiteCost() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AardvarkSloth());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AardvarkSloth());
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removePermanentToHand(gd, first);
            harness.getPermanentRemovalService().removePermanentToHand(gd, second);
        });
        harness.setHand(player1, List.of(new TaleOfMomo()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A creature leaving on a previous turn does not reduce the cost")
    void discountExpiresAtTurnBoundary() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AardvarkSloth());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, creature));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Plains()));
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new Plains()));
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TaleOfMomo()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castWithFullCost() {
        harness.castFromHand(player1, new TaleOfMomo(), "{2}{W}");
        harness.passBothPriorities();
    }
}
