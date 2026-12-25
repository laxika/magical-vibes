package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingEachPlayerLibraryExile;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({JaceArchitectOfThought.class, GiantGrowth.class, GrizzlyBears.class, Shock.class, AvenMindcensor.class,
        Forest.class, LeoninArbiter.class, OppositionAgent.class, PsychogenicProbe.class})
class JaceArchitectOfThoughtTest extends BaseCardTest {

    @Test
    @DisplayName("+1: a creature an opponent controls that attacks gets -1/-0")
    void plusOneShrinksOpposingAttacker() {
        addReadyJace(player1);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        activatePlusOne();

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities(); // resolve the delayed trigger

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("+1: your own attacking creatures are unaffected")
    void plusOneLeavesOwnAttackersAlone() {
        addReadyJace(player1);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        activatePlusOne();

        declareAttackers(player1, List.of(1));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("+1: the debuff stops applying once your next turn has begun")
    void plusOneWearsOffAtYourNextTurn() {
        addReadyJace(player1);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        activatePlusOne();

        endTurn(player1); // -> player2's turn, the effect is still active
        endTurn(player2); // -> player1's next turn, the effect expires here
        endTurn(player1); // -> player2's turn again

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("−2: the chosen pile goes to hand and the other to the bottom of the library")
    void minusTwoChosenPileToHandOtherToBottom() {
        Card shock = new Shock();
        Card giantGrowth = new GiantGrowth();
        Card bears = new GrizzlyBears();
        addReadyJace(player1);
        harness.setLibrary(player1, List.of(shock, giantGrowth, bears));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        // The opponent separates: Pile 1 = Shock, Pile 2 = Giant Growth + Grizzly Bears.
        harness.handleMultipleCardsChosen(player2, List.of(shock.getId()));
        // The controller takes Pile 1.
        harness.handleMayAbilityChosen(player1, true);
        // Two cards go to the bottom, so their order is chosen: Giant Growth first.
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1)));

        assertThat(gd.playerHands.get(player1.getId())).contains(shock);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(giantGrowth, bears);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(giantGrowth, bears);
    }

    @Test
    @DisplayName("−2: declining takes the other pile and a single leftover card needs no ordering")
    void minusTwoDecliningTakesOtherPile() {
        Card shock = new Shock();
        Card giantGrowth = new GiantGrowth();
        Card bears = new GrizzlyBears();
        addReadyJace(player1);
        harness.setLibrary(player1, List.of(shock, giantGrowth, bears));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        // Pile 1 = Shock, Pile 2 = Giant Growth + Grizzly Bears.
        harness.handleMultipleCardsChosen(player2, List.of(shock.getId()));
        // Declining takes Pile 2; Pile 1's single card goes to the bottom with no ordering prompt.
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).contains(giantGrowth, bears);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class)).isNull();
    }

    @Test
    @DisplayName("−8: exiles a nonland card from every library and offers them for free casting")
    void minusEightExilesFromEveryLibraryAndOffersFreeCasts() {
        Card ownShock = new Shock();
        Card opponentBears = new GrizzlyBears();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownShock));
        harness.setLibrary(player2, List.of(opponentBears));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        // The controller searches their own library first (they are the active player), then the opponent's.
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.exiledCards.stream().map(e -> e.card().getName()).toList())
                .containsExactlyInAnyOrder("Shock", "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.hasPendingInteraction(PendingEachPlayerLibraryExile.class)).isFalse();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CardPick.class);
    }

    @Test
    @DisplayName("−8: the exiled opponent's creature can be cast without paying its mana cost")
    void minusEightCastsExiledCardForFree() {
        Card ownShock = new Shock();
        Card opponentBears = new GrizzlyBears();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownShock));
        harness.setLibrary(player2, List.of(opponentBears));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        // Cast only the Grizzly Bears — no mana was added, so it can only resolve if it is free.
        harness.handleMultipleCardsChosen(player1, List.of(opponentBears.getId()));
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
    }

    @Test
    @DisplayName("−8: a library with no nonland card is simply shuffled and skipped")
    void minusEightSkipsLibraryWithoutNonlandCards() {
        Card ownShock = new Shock();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownShock));
        harness.setLibrary(player2, List.of());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.exiledCards.stream().map(e -> e.card().getName()).toList())
                .containsExactly("Shock");
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CardPick.class);
    }

    @Test
    @DisplayName("−8: failing to find in your own library still searches the opponent's library")
    void minusEightCanFailToFindInFirstLibrary() {
        Card ownCard = new GiantGrowth();
        Card opponentCard = new GrizzlyBears();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownCard));
        harness.setLibrary(player2, List.of(opponentCard));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);
        harness.handleCardChosen(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownCard);
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
        assertThat(gd.hasPendingInteraction(PendingEachPlayerLibraryExile.class)).isFalse();
    }

    @Test
    @DisplayName("−8: failing to find in the last library still offers previously exiled cards")
    void minusEightCanFailToFindInLastLibrary() {
        Card ownCard = new GrizzlyBears();
        Card opponentCard = new GiantGrowth();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownCard));
        harness.setLibrary(player2, List.of(opponentCard));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, -1);
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentCard);
        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
        assertThat(gd.hasPendingInteraction(PendingEachPlayerLibraryExile.class)).isFalse();
    }

    @Test
    @DisplayName("−8: the search of your own library counts as your library search; the opponent's library doesn't")
    void minusEightRecordsOnlyTheSearchOfYourOwnLibrary() {
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(new Shock()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);
        harness.handleCardChosen(player1, -1);

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
    }

    @Test
    @DisplayName("−8: an opponent's Aven Mindcensor limits each library to its top four cards")
    void minusEightSearchesOnlyTheTopFourUnderAvenMindcensor() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card deepShock = new Shock();
        Card opponentBears = new GrizzlyBears();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), deepShock));
        harness.setLibrary(player2, List.of(opponentBears));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        // Nothing among your top four cards is nonland: that search finds nothing and the opponent's library is next.
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().targetPlayerId()).isEqualTo(player2.getId());
        assertThat(search.params().cards()).containsExactly(opponentBears);
        assertThat(gd.playerDecks.get(player1.getId())).contains(deepShock);
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("−8: under Leonin Arbiter no library is searched, yet each player shuffles")
    void minusEightUnderLeoninArbiterSearchesNothingButShuffles() {
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        Card ownShock = new Shock();
        Card opponentBears = new GrizzlyBears();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownShock));
        harness.setLibrary(player2, List.of(opponentBears));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownShock);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentBears);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
        // "Then that player shuffles" still happens: Psychogenic Probe deals 2 to each shuffling player.
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("−8: an opponent's Opposition Agent makes the choice in your own library, then the next library is searched")
    void minusEightUnderOppositionAgentGoesOnToTheNextLibrary() {
        harness.addToBattlefield(player2, new OppositionAgent());
        Card ownShock = new Shock();
        Card opponentBears = new GrizzlyBears();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownShock));
        harness.setLibrary(player2, List.of(opponentBears));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch ownSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(ownSearch.decidingPlayerId()).isEqualTo(player2.getId());
        harness.handleCardChosen(player2, 0);

        assertThat(gd.exilePlayPermissionHolder(ownShock.getId())).isEqualTo(player2.getId());
        PendingInteraction.LibrarySearch opponentSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(opponentSearch).isNotNull();
        assertThat(opponentSearch.params().targetPlayerId()).isEqualTo(player2.getId());
        harness.handleCardChosen(player1, 0);

        // The Agent's exile isn't Jace's, so only the opponent's card is offered for free casting.
        PendingInteraction.CardPick castChoice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(castChoice).isNotNull();
        assertThat(castChoice.validCardIds()).containsExactly(opponentBears.getId());
    }

    @Test
    @DisplayName("−2: with fewer than three cards, the controller can choose an empty pile")
    void minusTwoAllowsEmptyPileWithShortLibrary() {
        Card first = new GiantGrowth();
        Card second = new GrizzlyBears();
        addReadyJace(player1);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(first, second));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player2, List.of());
        harness.handleMayAbilityChosen(player1, true);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second, first);
    }

    @Test
    @DisplayName("+1: the delayed ability continues after Jace leaves the battlefield")
    void plusOneContinuesWithoutJace() {
        Permanent jace = addReadyJace(player1);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        activatePlusOne();
        jace.setCounterCount(CounterType.LOYALTY, 0);
        harness.runStateBasedActions();
        harness.assertNotOnBattlefield(player1, "Jace, Architect of Thought");

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("−8: declining every free cast leaves the cards in exile with their original owners")
    void minusEightCanDeclineAllCasts() {
        Card ownCard = new GiantGrowth();
        Card opponentCard = new GrizzlyBears();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(ownCard));
        harness.setLibrary(player2, List.of(opponentCard));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.findExiledCard(ownCard.getId()).ownerId()).isEqualTo(player1.getId());
        assertThat(gd.findExiledCard(opponentCard.getId()).ownerId()).isEqualTo(player2.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.hasPendingInteraction(PendingEachPlayerLibraryExile.class)).isFalse();
        assertThat(countPermanents(player1, "Grizzly Bears")).isZero();
    }

    @Test
    @DisplayName("−2: revealing from an empty library neither draws nor opens a pile choice")
    void minusTwoWithEmptyLibrary() {
        addReadyJace(player1);
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void activatePlusOne() {
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
    }

    /**
     * Passes from {@code activePlayer}'s postcombat main through cleanup into the next player's turn.
     * Their hand is emptied first so the cleanup step never stops for a discard-to-hand-size choice.
     */
    private void endTurn(Player activePlayer) {
        harness.setHand(activePlayer, List.of());
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        for (int step = 0; step < 10 && activePlayer.getId().equals(gd.activePlayerId); step++) {
            harness.clearPriorityPassed();
            harness.passBothPriorities();
        }
    }

    private Permanent addReadyJace(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new JaceArchitectOfThought());
        perm.setCounterCount(CounterType.LOYALTY, 4);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }

    @Test
    @CardUsed(BonecrusherGiant.class)
    @DisplayName("−8: an exiled adventurer card may be cast as its Adventure (CR 716.3)")
    void minusEightCastsAnAdventurerCardAsItsAdventure() {
        BonecrusherGiant giant = new BonecrusherGiant();
        Permanent jace = addReadyJace(player1);
        jace.setCounterCount(CounterType.LOYALTY, 8);
        harness.setLibrary(player1, List.of(giant));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(giant.getId()));

        PendingInteraction.ColorChoice faces = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(faces).isNotNull();
        assertThat(faces.options()).containsExactly("Cast Bonecrusher Giant", "Cast Stomp");
        harness.handleListChoice(player1, "Cast Stomp");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }
}
