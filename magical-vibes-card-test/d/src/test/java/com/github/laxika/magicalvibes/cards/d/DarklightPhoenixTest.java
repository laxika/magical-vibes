package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

@CardUsed({DarklightPhoenix.class, Shock.class, GrizzlyBears.class})
class DarklightPhoenixTest extends BaseCardTest {

    private void killBears(int count) {
        harness.addMana(player1, ManaColor.RED, count);
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player2, new GrizzlyBears());
        }
        harness.setHand(player1, IntStream.range(0, count)
                .mapToObj(i -> (Card) new Shock()).toList());
        for (int i = 0; i < count; i++) {
            harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player2, "Grizzly Bears"));
        }
    }

    @Test
    @DisplayName("Returns from the graveyard at beginning of combat after two creatures died")
    void returnsAfterTwoCreaturesDied() {
        harness.setGraveyard(player1, List.of(new DarklightPhoenix()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        killBears(2);

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Darklight Phoenix");
        harness.assertNotInGraveyard(player1, "Darklight Phoenix");
    }

    @Test
    @DisplayName("Stays in the graveyard when only one creature died")
    void doesNotReturnAfterOneDeath() {
        harness.setGraveyard(player1, List.of(new DarklightPhoenix()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        killBears(1);

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);

        harness.assertInGraveyard(player1, "Darklight Phoenix");
        harness.assertNotOnBattlefield(player1, "Darklight Phoenix");
    }

    @Test
    @DisplayName("Does not return during the opponent's combat")
    void doesNotReturnDuringOpponentsCombat() {
        harness.setGraveyard(player1, List.of(new DarklightPhoenix()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        killBears(2);

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);

        harness.assertInGraveyard(player1, "Darklight Phoenix");
        harness.assertNotOnBattlefield(player1, "Darklight Phoenix");
    }
}
