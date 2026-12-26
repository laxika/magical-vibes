package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.t.TamiyoCollectorOfTales;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CounterType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CaitCageBrawler.class, Forest.class, LibraryOfLeng.class, TamiyoCollectorOfTales.class})
class CaitCageBrawlerTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking draws for both players and puts counters on Cait when the discards tie")
    void tiedDiscardManaValuesPutCountersOnCait() {
        Permanent cait = attackWith(
                List.of(new CaitCageBrawler()), new Forest(),
                List.of(new CaitCageBrawler()), new Forest());

        discardByName(player1, "Cait, Cage Brawler");
        discardByName(player2, "Cait, Cage Brawler");

        assertThat(gqs.getEffectivePower(gd, cait)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, cait)).isEqualTo(3);
    }

    @Test
    @DisplayName("Cait gets no counters when the defending player discards a higher-mana-value card")
    void higherDefendingDiscardDoesNotPutCountersOnCait() {
        Permanent cait = attackWith(
                List.of(new Forest()), new Forest(),
                List.of(new CaitCageBrawler()), new Forest());

        discardByName(player1, "Forest");
        discardByName(player2, "Cait, Cage Brawler");

        assertThat(gqs.getEffectivePower(gd, cait)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, cait)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cait has indestructible only during its controller's turn")
    void indestructibleDependsOnControllerTurn() {
        Permanent cait = addCreatureReady(player1, new CaitCageBrawler());

        harness.forceActivePlayer(player1);
        assertThat(gqs.hasKeyword(gd, cait, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.forceActivePlayer(player2);
        assertThat(gqs.hasKeyword(gd, cait, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("A strictly higher controller discard puts two counters on Cait")
    void higherControllerDiscardPutsCountersOnCait() {
        Permanent cait = attackWith(
                List.of(new CaitCageBrawler()), new Forest(),
                List.of(new Forest()), new Forest());

        harness.assertInHand(player1, "Forest");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        discardByName(player1, "Cait, Cage Brawler");
        discardByName(player2, "Forest");

        assertThat(gqs.getEffectivePower(gd, cait)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, cait)).isEqualTo(3);
        harness.assertInGraveyard(player1, "Cait, Cage Brawler");
        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Neither discard is revealed before the defending player chooses")
    void discardsWaitUntilBothPlayersHaveChosen() {
        attackWith(
                List.of(new CaitCageBrawler()), new Forest(),
                List.of(new CaitCageBrawler()), new Forest());

        discardByName(player1, "Cait, Cage Brawler");

        harness.assertNotInGraveyard(player1, "Cait, Cage Brawler");
        harness.assertInHand(player1, "Cait, Cage Brawler");

        discardByName(player2, "Cait, Cage Brawler");
        harness.assertInGraveyard(player1, "Cait, Cage Brawler");
        harness.assertInGraveyard(player2, "Cait, Cage Brawler");
    }
    private Permanent attackWith(List<Card> controllerHand, Card controllerDraw,
            List<Card> defendingHand, Card defendingDraw) {
        Permanent cait = addCreatureReady(player1, new CaitCageBrawler());
        harness.setHand(player1, controllerHand);
        harness.setHand(player2, defendingHand);
        harness.setLibrary(player1, List.of(controllerDraw));
        harness.setLibrary(player2, List.of(defendingDraw));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        return cait;
    }

    private void discardByName(Player player, String cardName) {
        List<Card> hand = gd.playerHands.get(player.getId());
        int index = -1;
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getName().equals(cardName)) {
                index = i;
                break;
            }
        }
        assertThat(index).as("card '%s' present in hand", cardName).isGreaterThanOrEqualTo(0);
        harness.handleCardChosen(player, index);
    }

    @Test
    @DisplayName("A card you discard onto your library unrevealed has no mana value, so it isn't the greatest")
    void unrevealedDiscardIsNeverTheGreatest() {
        Permanent cait = attackWith(
                List.of(new CaitCageBrawler()), new Forest(),
                List.of(new Forest()), new Forest());
        harness.addToBattlefield(player1, new LibraryOfLeng());

        discardByName(player1, "Cait, Cage Brawler");
        discardByName(player2, "Forest");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getName()).isEqualTo("Cait, Cage Brawler");
        assertThat(gqs.getEffectivePower(gd, cait)).isEqualTo(1);
    }

    @Test
    @DisplayName("Your discard is the greatest when nothing can make the defending player discard")
    void onlyYourDiscardIsTheGreatest() {
        harness.addToBattlefieldAndReturn(player2, new TamiyoCollectorOfTales())
                .setCounterCount(CounterType.LOYALTY, 4);
        Permanent cait = attackWith(
                List.of(new Forest()), new Forest(),
                List.of(new CaitCageBrawler()), new Forest());

        discardByName(player1, "Forest");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gqs.getEffectivePower(gd, cait)).isEqualTo(3);
    }

    @Test
    @DisplayName("Cait gets no counters when you have no card to discard")
    void noDiscardOfYoursPutsNoCounters() {
        Permanent cait = addCreatureReady(player1, new CaitCageBrawler());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(new Forest()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        discardByName(player2, "Forest");

        assertThat(gqs.getEffectivePower(gd, cait)).isEqualTo(1);
    }
}
