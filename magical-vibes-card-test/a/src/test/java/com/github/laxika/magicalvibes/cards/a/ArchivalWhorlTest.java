package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.j.JollyGerbils;
import com.github.laxika.magicalvibes.cards.r.RhysticStudy;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchivalWhorl.class, RhysticStudy.class, GrizzlyBears.class, ThayanEvokers.class, JollyGerbils.class,
        Twincast.class})
class ArchivalWhorlTest extends BaseCardTest {

    @Test
    @DisplayName("Without the Gift, each player shuffles and draws seven")
    void withoutGiftResetsEachPlayer() {
        harness.setHand(player1, List.of(new ArchivalWhorl(), new GrizzlyBears()));
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        setLibraries(20);

        cast(false);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(7);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(15);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(15);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(countPermanents(player2, "Rhystic Study")).isZero();
    }

    @Test
    @DisplayName("Promised Gift conjures Rhystic Study for the opponent and spares their zones")
    void promisedGiftConjuresRhysticStudy() {
        harness.setHand(player1, List.of(new ArchivalWhorl(), new GrizzlyBears()));
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        setLibraries(20);

        cast(true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(15);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(20);
        assertThat(countPermanents(player2, "Rhystic Study")).isEqualTo(1);
        assertThat(findPermanent(player2, "Rhystic Study").getCard().isToken()).isFalse();
    }

    @Test
    @DisplayName("Empty hands and graveyards still draw seven without shuffling the resolving spell")
    void emptyZonesDoNotShuffleResolvingSpell() {
        ArchivalWhorl spell = new ArchivalWhorl();
        harness.setHand(player1, List.of(spell));
        harness.setHand(player2, List.of());
        harness.setGraveyard(player1, List.of());
        harness.setGraveyard(player2, List.of());
        List<Card> library = new ArrayList<>();
        List<Card> opponentLibrary = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            library.add(new ArchivalWhorl());
            opponentLibrary.add(new ArchivalWhorl());
        }
        harness.setLibrary(player1, library);
        harness.setLibrary(player2, opponentLibrary);

        cast(false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrderElementsOf(library);
        assertThat(gd.playerHands.get(player2.getId())).containsExactlyInAnyOrderElementsOf(opponentLibrary);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.assertNotOnBattlefield(player2, "Rhystic Study");
    }

    private void cast(boolean giftPromised) {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castSorceryWithGift(player1, 0, List.of(), giftPromised);
        harness.passBothPriorities();
    }

    private void setLibraries(int size) {
        List<Card> library = new ArrayList<>();
        List<Card> opponentLibrary = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            library.add(new GrizzlyBears());
            opponentLibrary.add(new GrizzlyBears());
        }
        harness.setLibrary(player1, library);
        harness.setLibrary(player2, opponentLibrary);
    }

    @Test
    @DisplayName("The gift recipient conjures Rhystic Study, so only their conjure abilities trigger")
    void giftRecipientConjuresRhysticStudy() {
        harness.setHand(player1, List.of(new ArchivalWhorl()));
        setLibraries(20);
        Permanent ownEvokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Permanent opponentEvokers = harness.addToBattlefieldAndReturn(player2, new ThayanEvokers());

        cast(true);
        resolveAllTriggers();

        assertThat(countPermanents(player2, "Rhystic Study")).isEqualTo(1);
        assertThat(opponentEvokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(ownEvokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Jolly Gerbils draws for the given gift after the seven cards are drawn")
    void jollyGerbilsDrawsAfterSpellResolves() {
        harness.addToBattlefield(player1, new JollyGerbils());
        harness.setHand(player1, List.of(new ArchivalWhorl()));
        setLibraries(20);

        cast(true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(8);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(12);
    }

    @Test
    @DisplayName("A copy keeps the promised gift, so the opponent gets a second Rhystic Study and keeps their hand")
    void copyKeepsPromisedGift() {
        ArchivalWhorl whorl = new ArchivalWhorl();
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setHand(player1, List.of(whorl, new Twincast()));
        harness.setHand(player2, List.of(opponentCard));
        setLibraries(20);
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castSorceryWithGift(player1, 0, List.of(), true);
        harness.castInstant(player1, 0, whorl.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(countPermanents(player2, "Rhystic Study")).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);

        harness.passBothPriorities();

        assertThat(countPermanents(player2, "Rhystic Study")).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentCard);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(20);
    }
}
