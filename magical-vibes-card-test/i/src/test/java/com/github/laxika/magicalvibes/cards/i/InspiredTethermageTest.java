package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.a.AjaniTheGreathearted;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({InspiredTethermage.class, AjaniTheGreathearted.class})
class InspiredTethermageTest extends BaseCardTest {

    @Test
    @DisplayName("Empower Jace 2 creates a Jace token with two loyalty, which puts a +1/+1 counter on it")
    void empowerJaceCreatesTokenAndGrows() {
        Permanent tethermage = harness.addToBattlefieldAndReturn(player1, new InspiredTethermage());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> jaces = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
        assertThat(jaces).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
        assertThat(tethermage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activating a plus loyalty ability puts a +1/+1 counter on it")
    void plusLoyaltyAbilityTriggers() {
        Permanent tethermage = harness.addToBattlefieldAndReturn(player1, new InspiredTethermage());
        addReadyPlaneswalker(player1, new AjaniTheGreathearted(), 4);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(tethermage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activating a minus loyalty ability does not trigger it")
    void minusLoyaltyAbilityDoesNotTrigger() {
        Permanent tethermage = harness.addToBattlefieldAndReturn(player1, new InspiredTethermage());
        addReadyPlaneswalker(player1, new AjaniTheGreathearted(), 4);

        harness.activateAbility(player1, 1, 1, null, null);

        assertThat(gd.stack).noneMatch(e -> e.getCard() instanceof InspiredTethermage);
        assertThat(tethermage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A planeswalker entering under your control with loyalty counters triggers it")
    void planeswalkerEnteringTriggers() {
        Permanent tethermage = harness.addToBattlefieldAndReturn(player1, new InspiredTethermage());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromHand(player1, new AjaniTheGreathearted(), "{2}{G}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(tethermage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Loyalty counters an opponent puts on their planeswalker don't trigger it")
    void opponentsLoyaltyAbilityDoesNotTrigger() {
        Permanent tethermage = harness.addToBattlefieldAndReturn(player1, new InspiredTethermage());
        addReadyPlaneswalker(player2, new AjaniTheGreathearted(), 4);
        harness.forceActivePlayer(player2);

        harness.activateAbility(player2, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(tethermage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private Permanent addReadyPlaneswalker(Player player, Card card, int loyalty) {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player, card);
        planeswalker.setCounterCount(CounterType.LOYALTY, loyalty);
        planeswalker.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return planeswalker;
    }
}
