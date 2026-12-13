package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.d.DangerousWager;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MaraudingMako;
import com.github.laxika.magicalvibes.cards.p.Peek;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

@CardUsed({TinybonesPocketNuisance.class, DangerousWager.class, GrizzlyBears.class, MaraudingMako.class, Peek.class})
class TinybonesPocketNuisanceTest extends BaseCardTest {

    @Test
    @DisplayName("Entering makes each opponent discard a card, which triggers 1 damage to each opponent")
    void entersMakesOpponentDiscardAndPingsThem() {
        harness.setHand(player1, List.of(new TinybonesPocketNuisance()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("An opponent's discard deals 1 damage to that opponent")
    void opponentCyclingDealsDamageToOpponent() {
        harness.addToBattlefield(player1, new TinybonesPocketNuisance());
        harness.setHand(player2, List.of(new MaraudingMako()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player2, 0, null);
        resolveAllTriggers();

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Discarding several cards at once is one event that deals only 1 damage")
    void multiCardDiscardTriggersOnce() {
        harness.addToBattlefield(player1, new TinybonesPocketNuisance());
        harness.setHand(player1, new ArrayList<>(List.of(new DangerousWager(), new GrizzlyBears(), new Peek())));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0);
        resolveAllTriggers();

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
    }
}
