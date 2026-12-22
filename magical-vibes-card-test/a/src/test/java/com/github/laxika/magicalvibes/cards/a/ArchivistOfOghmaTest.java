package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DiabolicTutor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PathToExile;
import com.github.laxika.magicalvibes.cards.r.RampantGrowth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchivistOfOghma.class, Acquire.class, DiabolicTutor.class, Forest.class, GrizzlyBears.class,
        PathToExile.class, RampantGrowth.class})
class ArchivistOfOghmaTest extends BaseCardTest {

    @Test
    @DisplayName("When an opponent searches their library, you gain life and draw a card")
    void triggersWhenOpponentSearchesLibrary() {
        harness.addToBattlefield(player2, new ArchivistOfOghma());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.castFromHand(player1, new DiabolicTutor(), "{2}{B}{B}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(21);
        assertThat(gd.playerHands.get(player2.getId()))
                .singleElement()
                .isInstanceOf(GrizzlyBears.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when you search your own library")
    void doesNotTriggerWhenControllerSearchesOwnLibrary() {
        harness.addToBattlefield(player1, new ArchivistOfOghma());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.castFromHand(player1, new DiabolicTutor(), "{2}{B}{B}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.playerHands.get(player1.getId()))
                .singleElement()
                .isInstanceOf(GrizzlyBears.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Searching an empty library still triggers Archivist")
    void triggersWhenOpponentSearchesEmptyLibrary() {
        harness.addToBattlefield(player2, new ArchivistOfOghma());
        harness.setLibrary(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new DiabolicTutor()));

        harness.castFromHand(player1, new DiabolicTutor(), "{2}{B}{B}");
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertLife(player2, 21);
        assertThat(gd.playerHands.get(player2.getId()))
                .singleElement().isInstanceOf(DiabolicTutor.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Searching for a basic land still triggers when the library has no basic lands")
    void triggersWhenOpponentFindsNoMatchingCards() {
        harness.addToBattlefield(player2, new ArchivistOfOghma());
        harness.setLibrary(player1, List.of(new DiabolicTutor()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new DiabolicTutor()));

        harness.castFromHand(player1, new RampantGrowth(), "{1}{G}");
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertLife(player2, 21);
        assertThat(gd.playerHands.get(player2.getId()))
                .singleElement().isInstanceOf(DiabolicTutor.class);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Archivist flashed in before a search spell resolves sees the search")
    void flashedInArchivistTriggersForPendingSearchSpell() {
        harness.setLibrary(player1, List.of(new DiabolicTutor()));
        harness.setLibrary(player2, List.of(new DiabolicTutor()));
        harness.castFromHand(player1, new DiabolicTutor(), "{2}{B}{B}");

        harness.castFromHand(player2, new ArchivistOfOghma(), "{1}{W}");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Archivist of Oghma");
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player2, 21);
        assertThat(gd.playerHands.get(player2.getId()))
                .singleElement().isInstanceOf(DiabolicTutor.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({ArchivistOfOghma.class, Acquire.class, DiabolicTutor.class})
    @DisplayName("Neither player's Archivist triggers when a player searches another player's library")
    void doesNotTriggerWhenAnotherPlayersLibraryIsSearched() {
        harness.addToBattlefield(player1, new ArchivistOfOghma());
        harness.addToBattlefield(player2, new ArchivistOfOghma());
        harness.setLibrary(player1, List.of(new DiabolicTutor()));
        harness.setLibrary(player2, List.of(new DiabolicTutor()));
        harness.setHand(player1, List.of(new Acquire()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Acquire");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({ArchivistOfOghma.class, PathToExile.class, GrizzlyBears.class, Forest.class, DiabolicTutor.class})
    @DisplayName("Triggers after your own spell finishes letting an opponent search their library")
    void triggersWhenYourSpellMakesOpponentSearch() {
        castPathOnOpponentsCreature();

        harness.handleMayAbilityChosen(player2, true);
        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.handleCardChosen(player2, 0);
        harness.assertOnBattlefield(player2, "Forest");
        harness.assertLife(player1, 20);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        harness.assertLife(player1, 21);
        assertThat(gd.playerHands.get(player1.getId()))
                .singleElement().isInstanceOf(DiabolicTutor.class);
    }

    @Test
    @CardUsed({ArchivistOfOghma.class, PathToExile.class, GrizzlyBears.class, Forest.class, DiabolicTutor.class})
    @DisplayName("Does not trigger when an opponent declines an optional search")
    void doesNotTriggerWhenOpponentDeclinesSearch() {
        castPathOnOpponentsCreature();

        harness.handleMayAbilityChosen(player2, false);
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    private void castPathOnOpponentsCreature() {
        harness.addToBattlefield(player1, new ArchivistOfOghma());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new DiabolicTutor()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new PathToExile()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    @Test
    @DisplayName("Each Archivist triggers independently for the same search")
    void multipleArchivistsEachGainLifeAndDraw() {
        harness.addToBattlefield(player2, new ArchivistOfOghma());
        harness.addToBattlefield(player2, new ArchivistOfOghma());
        harness.setLibrary(player1, List.of(new DiabolicTutor()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new DiabolicTutor(), new DiabolicTutor()));

        harness.castFromHand(player1, new DiabolicTutor(), "{2}{B}{B}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertLife(player2, 22);
        assertThat(gd.playerHands.get(player2.getId()))
                .hasSize(2).allMatch(card -> card instanceof DiabolicTutor);
        assertThat(gd.stack).isEmpty();
    }
}
