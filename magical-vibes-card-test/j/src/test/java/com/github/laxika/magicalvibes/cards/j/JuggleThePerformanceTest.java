package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.m.MatterReshaper;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({JuggleThePerformance.class, Forest.class, GrizzlyBears.class, ThayanEvokers.class,
        MatterReshaper.class})
class JuggleThePerformanceTest extends BaseCardTest {

    @Test
    @DisplayName("Each player discards their hand, then conjures duplicates of seven random cards from the library of the player to their right")
    void discardsEachHandAndConjuresSevenDuplicatesFromThePlayerToTheRight() {
        harness.setHand(player1, List.of(new JuggleThePerformance(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, sevenOf(GrizzlyBears::new));
        harness.setLibrary(player2, sevenOf(Forest::new));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).anyMatch(card -> card.getName().equals("Grizzly Bears"));
        assertThat(gd.playerGraveyards.get(player2.getId())).anyMatch(card -> card.getName().equals("Forest"));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(7)
                .allMatch(card -> card.getName().equals("Forest"));
        assertThat(gd.playerHands.get(player2.getId())).hasSize(7)
                .allMatch(card -> card.getName().equals("Grizzly Bears"));
        assertThat(gd.playerHands.get(player1.getId()))
                .allMatch(card -> card.isConjured() && card.getOwnerId().equals(player1.getId()));
        assertThat(gd.playerHands.get(player2.getId()))
                .allMatch(card -> card.isConjured() && card.getOwnerId().equals(player2.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(7);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(7);
    }

    @Test
    @DisplayName("Mana of any type can be spent to cast a duplicate, so red mana pays a colorless {C} symbol")
    void duplicatesCanBeCastWithManaOfAnyType() {
        harness.setHand(player1, List.of(new JuggleThePerformance()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, sevenOf(Forest::new));
        harness.setLibrary(player2, sevenOf(MatterReshaper::new));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Matter Reshaper"));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(6);
    }

    @Test
    @DisplayName("Each player conjures, so each player's conjure abilities trigger")
    void eachPlayerConjuresSoEachPlayersConjureAbilitiesTrigger() {
        Permanent ownEvokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Permanent opponentEvokers = harness.addToBattlefieldAndReturn(player2, new ThayanEvokers());
        harness.setHand(player1, List.of(new JuggleThePerformance()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0);
        resolveAllTriggers();

        assertThat(ownEvokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opponentEvokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The log doesn't name the random library cards whose duplicates are conjured")
    void logNamesNoRandomLibraryCard() {
        harness.setHand(player1, List.of(new JuggleThePerformance()));
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, sevenOf(ThayanEvokers::new));
        harness.setLibrary(player2, sevenOf(ThayanEvokers::new));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Thayan Evokers"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                player1.getUsername() + " conjures 7 cards into their hand."));
    }

    @Test
    @DisplayName("Seven random cards are seven different cards: a smaller library gives one duplicate of each of its cards")
    void conjuresOneDuplicateOfEachCardOfASmallerLibrary() {
        harness.setHand(player1, List.of(new JuggleThePerformance()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new GrizzlyBears(), new ThayanEvokers()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Grizzly Bears", "Thayan Evokers");
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                player1.getUsername() + " conjures 3 cards into their hand."));
    }

    private static List<Card> sevenOf(Supplier<Card> card) {
        return Stream.generate(card).limit(7).toList();
    }
}
