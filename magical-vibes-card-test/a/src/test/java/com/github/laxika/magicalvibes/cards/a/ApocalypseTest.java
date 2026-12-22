package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.j.JackalPup;
import com.github.laxika.magicalvibes.cards.j.JinxedIdol;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.s.Shocker;
import com.github.laxika.magicalvibes.cards.w.Warmth;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Apocalypse.class, JackalPup.class, Island.class, JinxedIdol.class, Mountain.class,
        Shocker.class, Warmth.class, Pacifism.class, LibraryOfLeng.class})
class ApocalypseTest extends BaseCardTest {

    private void addCost() {
        // {2}{R}{R}{R}
        harness.addMana(player1, ManaColor.RED, 5);
    }

    @Test
    @DisplayName("Exiles every permanent on both battlefields, lands included")
    void exilesAllPermanents() {
        harness.addToBattlefield(player1, new JackalPup());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new JinxedIdol());
        harness.addToBattlefield(player1, new Warmth());
        harness.addToBattlefield(player2, new JackalPup());
        harness.addToBattlefield(player2, new Mountain());
        harness.setHand(player1, List.of(new Apocalypse()));
        addCost();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Jackal Pup", "Island", "Jinxed Idol", "Warmth");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Jackal Pup", "Mountain");
    }

    @Test
    @DisplayName("Caster discards their hand; opponent's hand is untouched")
    void discardsOnlyCastersHand() {
        harness.setHand(player1, List.of(new Apocalypse(), new Shocker(), new JackalPup()));
        harness.setHand(player2, List.of(new Mountain(), new Island()));
        addCost();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Mountain", "Island");
        harness.assertInGraveyard(player1, "Shocker");
        harness.assertInGraveyard(player1, "Jackal Pup");
    }

    @Test
    @DisplayName("Exiles an opponent-controlled permanent to its owner's exile, without destroying it")
    void exilesPermanentToOwnersZone() {
        JackalPup pup = new JackalPup();
        pup.setOwnerId(player1.getId());
        harness.addToBattlefield(player2, pup);
        harness.setHand(player1, List.of(new Apocalypse(), new Shocker()));
        addCost();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(pup);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        harness.assertNotInGraveyard(player1, "Jackal Pup");
        harness.assertNotInGraveyard(player2, "Jackal Pup");
        harness.assertInGraveyard(player1, "Shocker");
        harness.assertInGraveyard(player1, "Apocalypse");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An Aura is exiled along with the creature it enchants instead of going to the graveyard")
    void exilesAttachedAura() {
        Permanent pup = harness.addToBattlefieldAndReturn(player1, new JackalPup());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        pacifism.setAttachedTo(pup.getId());
        harness.setHand(player1, List.of(new Apocalypse()));
        addCost();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(pup.getCard());
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(pacifism.getCard());
        harness.assertNotInGraveyard(player2, "Pacifism");
    }

    @Test
    @DisplayName("Library of Leng is exiled before the discard, so it can't replace where the hand goes")
    void exilesLibraryOfLengBeforeDiscard() {
        harness.addToBattlefield(player1, new LibraryOfLeng());
        Shocker shocker = new Shocker();
        harness.setHand(player1, List.of(new Apocalypse(), shocker));
        addCost();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Library of Leng");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(shocker);
        harness.assertInGraveyard(player1, "Shocker");
    }

    @Test
    @DisplayName("Resolves with an empty hand and empty board")
    void resolvesWithNothingToHit() {
        harness.setHand(player1, List.of(new Apocalypse()));
        addCost();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Apocalypse");
    }
}
