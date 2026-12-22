package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.u.UnlicensedDisintegration;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArborbackStomper.class, UnlicensedDisintegration.class})
class ArborbackStomperTest extends BaseCardTest {

    @Test
    @DisplayName("Entering the battlefield gains 5 life")
    void entryGainsFiveLife() {
        harness.castFromHand(player1, new ArborbackStomper(), "{3}{G}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(25);
    }

    @Test
    @DisplayName("Life gain waits for the enter trigger to resolve")
    void lifeGainUsesTheStack() {
        harness.castFromHand(player1, new ArborbackStomper(), "{3}{G}{G}");

        harness.assertLife(player1, 20);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Arborback Stomper");
        harness.assertLife(player1, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The second player's Stomper gains life only for its controller")
    void secondPlayerGainsLife() {
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new ArborbackStomper(), "{3}{G}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 25);
    }

    @Test
    @CardUsed({ArborbackStomper.class, UnlicensedDisintegration.class})
    @DisplayName("Still gains 5 life when the Stomper is destroyed in response to its enter trigger")
    void gainsLifeAfterSourceIsDestroyed() {
        harness.castFromHand(player1, new ArborbackStomper(), "{3}{G}{G}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new UnlicensedDisintegration()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Arborback Stomper"));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Arborback Stomper");
        harness.assertLife(player1, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 20);
    }
}
