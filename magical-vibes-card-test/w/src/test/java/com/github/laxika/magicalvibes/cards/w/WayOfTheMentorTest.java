package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WayOfTheMentor.class, LilianaVess.class, FountainOfYouth.class})
class WayOfTheMentorTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 5, creating a Jace token with 5 loyalty")
    void entersEmpowersJaceFive() {
        harness.setHand(player1, List.of(new WayOfTheMentor()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(5));
    }

    @Test
    @DisplayName("Gaining life puts a loyalty counter on each planeswalker you control, not an opponent's")
    void gainingLifeAddsLoyaltyToYourPlaneswalkers() {
        harness.addToBattlefield(player1, new WayOfTheMentor());
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player2, new LilianaVess());
        Permanent mine = gd.playerBattlefields.get(player1.getId()).get(2);
        Permanent theirs = gd.playerBattlefields.get(player2.getId()).getFirst();
        mine.setCounterCount(CounterType.LOYALTY, 3);
        theirs.setCounterCount(CounterType.LOYALTY, 3);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(mine.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(theirs.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }
}
