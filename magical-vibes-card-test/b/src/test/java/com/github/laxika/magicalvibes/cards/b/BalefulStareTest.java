package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LavaAxe;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.t.Taiga;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalefulStare.class, Forest.class, GrizzlyBears.class, LavaAxe.class, Mountain.class, Taiga.class})
class BalefulStareTest extends BaseCardTest {

    private void castBalefulStare() {
        harness.setHand(player1, List.of(new BalefulStare()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    @Test
    @DisplayName("Draws a card for each Mountain and red card in the opponent's hand")
    void drawsForEachMountainAndRedCard() {
        harness.setHand(player2, List.of(
                new Mountain(), new LavaAxe(), new Forest()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBalefulStare();

        // Mountain (subtype) + Lava Axe (red) = 2 draws; Forest matches neither.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 2);
        assertThat(gameLogContains("reveals their hand")).isTrue();
    }

    @Test
    @DisplayName("A Mountain is counted via its land subtype")
    void countsMountainSubtype() {
        harness.setHand(player2, List.of(new Mountain()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBalefulStare();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);
    }

    @Test
    @DisplayName("A red card is counted via its color")
    void countsRedCard() {
        harness.setHand(player2, List.of(new LavaAxe()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBalefulStare();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);
    }

    @Test
    @DisplayName("Draws nothing when the hand has no Mountains or red cards")
    void ignoresNonMatchingCards() {
        harness.setHand(player2, List.of(new Forest(), new GrizzlyBears()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBalefulStare();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
    }

    @Test
    @DisplayName("Draws nothing against an empty hand")
    void emptyHandDrawsNothing() {
        harness.setHand(player2, List.of());
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBalefulStare();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
    }

    @Test
    @DisplayName("Counts the opponent's hand at resolution rather than when cast")
    void countsHandAtResolution() {
        harness.setHand(player1, List.of(new BalefulStare()));
        harness.setHand(player2, List.of(new Mountain(), new LavaAxe()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castSorcery(player1, 0, player2.getId());
        harness.setHand(player2, List.of(new Forest()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
        assertThat(gameLogContains("reveals their hand")).isTrue();
    }

    @Test
    @DisplayName("Counts each matching copy and leaves the revealed hand intact")
    void countsDuplicatesWithoutChangingOpponentHand() {
        Mountain firstMountain = new Mountain();
        Mountain secondMountain = new Mountain();
        LavaAxe firstAxe = new LavaAxe();
        LavaAxe secondAxe = new LavaAxe();
        Forest forest = new Forest();
        List<Card> opponentHand =
                List.of(firstMountain, secondMountain, firstAxe, secondAxe, forest);
        harness.setHand(player2, opponentHand);
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBalefulStare();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 4);
        assertThat(gd.playerHands.get(player2.getId())).containsExactlyElementsOf(opponentHand);
    }

    @Test
    @CardUsed(Taiga.class)
    @DisplayName("A nonbasic land with the Mountain type is counted once")
    void countsNonbasicMountain() {
        harness.setHand(player2, List.of(new Taiga(), new Forest()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castBalefulStare();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);
    }

    @Test
    @DisplayName("Ignores Mountains and red cards in the caster's own hand")
    void ignoresCastersOwnHand() {
        Mountain ownMountain = new Mountain();
        LavaAxe ownAxe = new LavaAxe();
        harness.setHand(player1, List.of(new BalefulStare(), ownMountain, ownAxe));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownMountain, ownAxe);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
    }

    @Test
    @DisplayName("Cannot target yourself")
    void cannotTargetSelf() {
        harness.setHand(player1, List.of(new BalefulStare()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    @Test
    @DisplayName("Baleful Stare goes to the caster's graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        harness.setHand(player2, List.of(new LavaAxe()));

        castBalefulStare();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Baleful Stare");
    }
}
