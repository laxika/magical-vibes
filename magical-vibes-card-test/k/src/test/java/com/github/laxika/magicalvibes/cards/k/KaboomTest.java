package com.github.laxika.magicalvibes.cards.k;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({Kaboom.class, Forest.class, GlorySeeker.class, Island.class, JaceBeleren.class})
class KaboomTest extends BaseCardTest {

    @Test
    @DisplayName("For each target, reveals until a nonland card, deals its mana value, then bottoms the revealed cards before the next target")
    void revealsAndDealsSeparatelyForEachTarget() {
        Card forest = new Forest();
        Card firstGlorySeeker = new GlorySeeker();
        Card island = new Island();
        Card secondGlorySeeker = new GlorySeeker();
        harness.setLibrary(player1, List.of(forest, firstGlorySeeker, island, secondGlorySeeker));
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, List.of(player1.getId(), player2.getId()));

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);

        PendingInteraction.LibraryReorder firstReorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(firstReorder.cards()).containsExactly(forest, firstGlorySeeker);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        PendingInteraction.LibraryReorder secondReorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(secondReorder.cards()).containsExactly(island, secondGlorySeeker);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactly(firstGlorySeeker, forest, secondGlorySeeker, island);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Can target a planeswalker and removes loyalty equal to the revealed mana value")
    void canTargetPlaneswalkerAndDealsRevealedManaValueAsLoyaltyDamage() {
        var jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        Card revealed = new GlorySeeker();
        harness.setLibrary(player1, List.of(revealed));
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, List.of(jace.getId()));

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(revealed);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An empty library deals no damage")
    void targetedEmptyLibraryDealsNoDamage() {
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A library of only lands deals no damage and bottoms every revealed card")
    void targetedAllLandLibraryPutsAllRevealedCardsOnBottomWithoutDamage() {
        Card forest = new Forest();
        Card island = new Island();
        harness.setLibrary(player1, List.of(forest, island));
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(island, forest);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Resolves with no targets and does nothing")
    void canResolveWithNoTargets() {
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A nonland card put on the bottom can be revealed again for the next target")
    void sameNonlandCanBeRevealedAgainForTheNextTarget() {
        Card revealed = new GlorySeeker();
        harness.setLibrary(player1, List.of(revealed));
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, List.of(player1.getId(), player2.getId()));

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(revealed);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Stops at the first nonland card and keeps unrevealed cards above the bottomed ones")
    void stopsAtFirstNonlandAndKeepsUnrevealedCardsAboveTheBottomedCards() {
        Card forest = new Forest();
        Card revealed = new GlorySeeker();
        Card untouched = new Kaboom();
        harness.setLibrary(player1, List.of(forest, revealed, untouched));
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player2, 18);
        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder.cards()).containsExactly(forest, revealed);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched, revealed, forest);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Handles the targets in turn order from the active player, whatever order they were chosen in")
    void processesTargetsInActivePlayerOrderRegardlessOfSelectionOrder() {
        Card first = new GlorySeeker();
        Card second = new Kaboom();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castAndResolveSorcery(player1, 0, List.of(player2.getId(), player1.getId()));

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 15);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Can't choose the same player twice")
    void cannotChooseTheSamePlayerTwice() {
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(player2.getId(), player2.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a creature")
    void cannotTargetCreature() {
        var creature = addCreatureReady(player2, new GlorySeeker());
        harness.setHand(player1, List.of(new Kaboom()));
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }
}
