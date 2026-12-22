package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeylineOfPunishment;
import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArbiterOfKnollridge.class, PlatinumAngel.class, AjanisPridemate.class, LeylineOfPunishment.class})
class ArbiterOfKnollridgeTest extends BaseCardTest {

    @Test
    @DisplayName("ETB sets each player's life total to the highest among all players")
    void etbSetsLifeToHighest() {
        harness.setLife(player1, 10);
        harness.setLife(player2, 30);
        harness.castFromHand(player1, new ArbiterOfKnollridge(), "{6}{W}");

        harness.passBothPriorities(); // resolve creature spell (puts ETB on stack)
        harness.passBothPriorities(); // resolve ETB trigger

        harness.assertLife(player1, 30);
        harness.assertLife(player2, 30);
    }

    @Test
    @DisplayName("ETB leaves life unchanged when all players already share the highest total")
    void etbNoChangeWhenAlreadyEqual() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.castFromHand(player1, new ArbiterOfKnollridge(), "{6}{W}");

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("ETB raises the caster when an opponent has more life")
    void etbRaisesCasterWhenOpponentAhead() {
        harness.setLife(player1, 5);
        harness.setLife(player2, 18);
        harness.castFromHand(player1, new ArbiterOfKnollridge(), "{6}{W}");

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("ETB raises an opponent when the controller has the highest life total")
    void etbRaisesOpponentWhenControllerAhead() {
        harness.setLife(player1, 30);
        harness.setLife(player2, 10);
        harness.castFromHand(player1, new ArbiterOfKnollridge(), "{6}{W}");

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 30);
        harness.assertLife(player2, 30);
    }

    @Test
    @DisplayName("ETB uses the highest life total when its trigger resolves")
    void etbEvaluatesHighestLifeAtResolution() {
        harness.setLife(player1, 10);
        harness.setLife(player2, 20);
        harness.castFromHand(player1, new ArbiterOfKnollridge(), "{6}{W}");

        harness.passBothPriorities();
        harness.setLife(player1, 40);
        harness.passBothPriorities();

        harness.assertLife(player1, 40);
        harness.assertLife(player2, 40);
    }

    @Test
    @DisplayName("Entering without being cast also equalizes life totals")
    void enteringWithoutCastingEqualizesLife() {
        harness.setLife(player1, 12);
        harness.setLife(player2, 25);

        harness.enterBattlefieldAndReturn(player1, new ArbiterOfKnollridge());
        harness.passBothPriorities();

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 25);
    }

    @Test
    @CardUsed({ArbiterOfKnollridge.class, PlatinumAngel.class})
    @DisplayName("ETB preserves a negative highest life total when players cannot lose")
    void etbUsesNegativeHighestLifeTotal() {
        harness.addToBattlefield(player1, new PlatinumAngel());
        harness.addToBattlefield(player2, new PlatinumAngel());
        harness.setLife(player1, -10);
        harness.setLife(player2, -5);
        harness.castFromHand(player1, new ArbiterOfKnollridge(), "{6}{W}");

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, -5);
        harness.assertLife(player2, -5);
    }

    @Test
    @CardUsed({ArbiterOfKnollridge.class, AjanisPridemate.class})
    @DisplayName("Only the player whose life total rises gains life, as a single life gain")
    void raisedLifeTotalTriggersLifeGainAbilitiesOnce() {
        Permanent controllersPridemate = harness.addToBattlefieldAndReturn(player1, new AjanisPridemate());
        Permanent opponentsPridemate = harness.addToBattlefieldAndReturn(player2, new AjanisPridemate());
        harness.setLife(player1, 10);
        harness.setLife(player2, 30);

        harness.enterBattlefieldAndReturn(player1, new ArbiterOfKnollridge());
        resolveAllTriggers();

        harness.assertLife(player1, 30);
        harness.assertLife(player2, 30);
        assertThat(controllersPridemate.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opponentsPridemate.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed({ArbiterOfKnollridge.class, LeylineOfPunishment.class})
    @DisplayName("Life totals stay as they are while players can't gain life")
    void lifeTotalDoesNotRiseWhenPlayersCannotGainLife() {
        harness.addToBattlefield(player2, new LeylineOfPunishment());
        harness.setLife(player1, 10);
        harness.setLife(player2, 30);

        harness.enterBattlefieldAndReturn(player1, new ArbiterOfKnollridge());
        resolveAllTriggers();

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 30);
    }
}
