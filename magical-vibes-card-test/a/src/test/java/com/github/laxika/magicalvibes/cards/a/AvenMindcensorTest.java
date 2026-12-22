package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Bribery;
import com.github.laxika.magicalvibes.cards.d.DiabolicTutor;
import com.github.laxika.magicalvibes.cards.c.Cultivate;
import com.github.laxika.magicalvibes.cards.o.Ovinize;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RampantGrowth;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvenMindcensor.class, DiabolicTutor.class, Forest.class, GrizzlyBears.class,
        Island.class, Plains.class, RampantGrowth.class, Swamp.class, Cultivate.class, Ovinize.class,
        Bribery.class})
class AvenMindcensorTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent's tutor search only sees the top four cards of their library")
    void opponentSearchLimitedToTopFour() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        setupTutor(player1);
        setSixCardLibrary(player1);

        harness.passBothPriorities(); // resolve Diabolic Tutor -> search prompt

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        // Only the top four cards (Plains, Swamp, Forest, Island) are searchable; the two
        // Grizzly Bears deeper in the library are hidden.
        assertThat(search.params().cards()).hasSize(4);
        assertThat(search.params().cards().stream().map(Card::getName))
                .containsExactlyInAnyOrder("Plains", "Swamp", "Forest", "Island");
    }

    @Test
    @DisplayName("A card found among the top four is put into hand")
    void choosingFromTopFourPutsCardInHand() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        setupTutor(player1);
        setSixCardLibrary(player1);

        harness.passBothPriorities();

        String chosenName = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().getFirst().getName();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).anyMatch(c -> c.getName().equals(chosenName));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A player's own Aven Mindcensor does not limit their own search")
    void ownAvenMindcensorDoesNotLimitOwnSearch() {
        harness.addToBattlefield(player1, new AvenMindcensor());
        setupTutor(player1);
        setSixCardLibrary(player1);

        harness.passBothPriorities();

        // Aven Mindcensor only affects opponents, so player1 still searches their whole library.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(6);
    }

    @Test
    @DisplayName("A restricted search that finds nothing in the top four finds nothing at all")
    void noMatchingCardInTopFourFindsNothing() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        harness.castFromHand(player1, new RampantGrowth(), "{1}{G}");

        // Only basic land is a Forest sitting fifth; the top four are all Grizzly Bears.
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new Forest()));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(entry -> entry.contains("searches their library but finds no basic land"));
        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().hasType(CardType.LAND) && p.isTapped());
    }

    @Test
    @CardUsed({Ovinize.class})
    @DisplayName("An Aven Mindcensor that has lost its abilities does not limit searches")
    void losingAbilitiesStopsRestrictingSearches() {
        var mindcensor = harness.addToBattlefieldAndReturn(player2, new AvenMindcensor());
        harness.setHand(player1, List.of(new Ovinize()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN,
                () -> harness.castAndResolveInstant(player1, 0, mindcensor.getId()));

        setupTutor(player1);
        setSixCardLibrary(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(6);
    }

    @Test
    @CardUsed({Cultivate.class})
    @DisplayName("Finding one card does not bring the fifth card into the same search")
    void laterPicksStayWithinOriginalTopFour() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        harness.castFromHand(player1, new Cultivate(), "{2}{G}");
        Card plains = new Plains();
        Card swamp = new Swamp();
        Card forest = new Forest();
        Card island = new Island();
        Card deeperForest = new Forest();
        harness.setLibrary(player1, List.of(plains, swamp, forest, island, deeperForest));
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(swamp, forest, island);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).contains(swamp).doesNotContain(deeperForest);
        assertThat(gd.playerDecks.get(player1.getId())).contains(deeperForest);
    }

    @Test
    @DisplayName("A library of fewer than four cards is searched in full")
    void shortLibrarySearchesAllRemainingCards() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        setupTutor(player1);
        Card forest = new Forest();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(forest, plains));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(forest, plains);
        harness.handleCardChosen(player1, 1);
        harness.assertInHand(player1, "Plains");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
    }

    @Test
    @CardUsed({Bribery.class})
    @DisplayName("An opponent searching the library of Aven Mindcensor's controller only sees its top four cards")
    void opponentSearchOfControllersLibraryIsLimited() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card reachableBears = new GrizzlyBears();
        Card deeperBears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(new Plains(), new Swamp(), new Forest(), reachableBears, deeperBears));

        castBribery();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(reachableBears);
        harness.handleCardChosen(player1, 0);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(4).contains(deeperBears);
    }

    @Test
    @CardUsed({Bribery.class})
    @DisplayName("Aven Mindcensor's controller searches an opponent's whole library")
    void controllerSearchOfOpponentsLibraryIsNotLimited() {
        harness.addToBattlefield(player1, new AvenMindcensor());
        Card deepBears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(new Plains(), new Swamp(), new Forest(), new Island(), deepBears));

        castBribery();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(deepBears);
    }

    @Test
    @DisplayName("Cast with flash in response to a tutor, it limits that tutor's search")
    void flashedInResponseLimitsPendingSearch() {
        setSixCardLibrary(player1);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            setupTutor(player1);
            harness.castFromHand(player2, new AvenMindcensor(), "{2}{W}");
            harness.passBothPriorities();
            harness.assertOnBattlefield(player2, "Aven Mindcensor");
            harness.passBothPriorities();
        });

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Plains", "Swamp", "Forest", "Island");
    }

    private void castBribery() {
        harness.setHand(player1, List.of(new Bribery()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    private void setupTutor(com.github.laxika.magicalvibes.model.Player player) {
        harness.castFromHand(player, new DiabolicTutor(), "{2}{B}{B}");
    }

    private void setSixCardLibrary(com.github.laxika.magicalvibes.model.Player player) {
        harness.setLibrary(player, List.of(new Plains(), new Swamp(), new Forest(), new Island(),
                new GrizzlyBears(), new GrizzlyBears()));
    }
}
