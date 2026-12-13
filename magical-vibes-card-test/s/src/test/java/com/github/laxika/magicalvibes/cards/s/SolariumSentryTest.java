package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GoblinRaider;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SolariumSentry.class, GoblinRaider.class, HillGiant.class})
class SolariumSentryTest extends BaseCardTest {

    private void opponentCasts(Card card, String cost) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, card, cost);
    }

    @Test
    @DisplayName("Gains 2 life when an opponent casts a spell with mana value 2 or less")
    void gainsLifeOnCheapOpponentSpell() {
        harness.addToBattlefield(player1, new SolariumSentry());

        opponentCasts(new GoblinRaider(), "{1}{R}");
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Does not trigger when an opponent casts a spell with mana value 3 or greater")
    void doesNotTriggerOnExpensiveSpell() {
        harness.addToBattlefield(player1, new SolariumSentry());

        opponentCasts(new HillGiant(), "{3}{R}");

        assertThat(gd.stack).noneMatch(e -> e.getEntryType() == StackEntryType.TRIGGERED_ABILITY);
    }

    @Test
    @DisplayName("Does not trigger when its controller casts a cheap spell")
    void doesNotTriggerOnOwnSpell() {
        harness.addToBattlefield(player1, new SolariumSentry());

        harness.castFromHand(player1, new GoblinRaider(), "{1}{R}");

        assertThat(gd.stack).noneMatch(e -> e.getEntryType() == StackEntryType.TRIGGERED_ABILITY);
    }
}
