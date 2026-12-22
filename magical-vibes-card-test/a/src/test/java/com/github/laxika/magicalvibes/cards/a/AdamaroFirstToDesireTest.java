package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.HandOfHonor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdamaroFirstToDesire.class, HandOfHonor.class})
class AdamaroFirstToDesireTest extends BaseCardTest {

    @Test
    @DisplayName("Power and toughness equal the largest opponent hand size")
    void powerAndToughnessEqualLargestOpponentHandSize() {
        harness.setHand(player1, List.of(new HandOfHonor(), new HandOfHonor(), new HandOfHonor(), new HandOfHonor(), new HandOfHonor()));
        harness.setHand(player2, List.of(new HandOfHonor(), new HandOfHonor(), new HandOfHonor()));
        Permanent adamaro = harness.addToBattlefieldAndReturn(player1, new AdamaroFirstToDesire());

        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isEqualTo(3);
    }

    @Test
    @DisplayName("Updates when an opponent's hand size changes")
    void updatesWhenOpponentsHandSizeChanges() {
        harness.setHand(player2, List.of(new HandOfHonor(), new HandOfHonor()));
        Permanent adamaro = harness.addToBattlefieldAndReturn(player1, new AdamaroFirstToDesire());

        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(2);

        harness.setHand(player2, List.of(new HandOfHonor(), new HandOfHonor(), new HandOfHonor(), new HandOfHonor()));

        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isEqualTo(4);
    }

    @Test
    @DisplayName("Uses the current controller's opponent's hand")
    void usesCurrentControllersOpponentHand() {
        harness.setHand(player1, List.of(new HandOfHonor(), new HandOfHonor(), new HandOfHonor(), new HandOfHonor()));
        harness.setHand(player2, List.of(new HandOfHonor()));
        Permanent adamaro = harness.addToBattlefieldAndReturn(player2, new AdamaroFirstToDesire());

        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isEqualTo(4);
    }

    @Test
    @DisplayName("Is 0/0 when opponents have no cards in hand")
    void isZeroZeroWithEmptyOpponentHands() {
        harness.setHand(player1, List.of(new HandOfHonor(), new HandOfHonor(), new HandOfHonor()));
        harness.setHand(player2, List.of());
        Permanent adamaro = harness.addToBattlefieldAndReturn(player1, new AdamaroFirstToDesire());

        assertThat(gqs.getEffectivePower(gd, adamaro)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isZero();
    }

    @Test
    @DisplayName("Power and toughness decrease when the opponent's hand shrinks")
    void decreasesWhenOpponentsHandShrinks() {
        harness.setHand(player2, List.of(new HandOfHonor(), new HandOfHonor(), new HandOfHonor()));
        Permanent adamaro = harness.addToBattlefieldAndReturn(player1, new AdamaroFirstToDesire());

        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isEqualTo(3);

        harness.setHand(player2, List.of(new HandOfHonor()));

        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isEqualTo(1);
    }

    @Test
    @DisplayName("Dies when the opponent's hand becomes empty")
    void diesWhenOpponentsHandBecomesEmpty() {
        harness.setHand(player1, List.of(new HandOfHonor(), new HandOfHonor()));
        harness.setHand(player2, List.of(new HandOfHonor()));
        Permanent adamaro = harness.addToBattlefieldAndReturn(player1, new AdamaroFirstToDesire());
        harness.runStateBasedActions();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(adamaro);

        harness.setHand(player2, List.of());
        harness.runStateBasedActions();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(adamaro);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(adamaro.getCard());
    }

    @Test
    @DisplayName("A +1/+1 counter adds to the hand-size value and keeps it alive when the opponent's hand is empty")
    void plusOneCounterAddsToHandSizeValue() {
        harness.setHand(player2, List.of(new HandOfHonor(), new HandOfHonor()));
        Permanent adamaro = harness.addToBattlefieldAndReturn(player1, new AdamaroFirstToDesire());
        adamaro.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isEqualTo(3);

        harness.setHand(player2, List.of());
        harness.runStateBasedActions();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(adamaro);
        assertThat(gqs.getEffectivePower(gd, adamaro)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, adamaro)).isEqualTo(1);
    }

    @Test
    @DisplayName("Power and toughness follow the opponent's hand while the card is in its owner's graveyard")
    void hasHandSizeValueInGraveyard() {
        AdamaroFirstToDesire adamaro = new AdamaroFirstToDesire();
        harness.setGraveyard(player1, List.of(adamaro));
        harness.setHand(player1, List.of(new HandOfHonor()));
        harness.setHand(player2, List.of(new HandOfHonor(), new HandOfHonor(), new HandOfHonor()));

        assertThat(gqs.getEffectiveCardPower(gd, adamaro)).isEqualTo(3);
        assertThat(gqs.getEffectiveCardToughness(gd, adamaro)).isEqualTo(3);

        harness.setHand(player2, List.of());

        assertThat(gqs.getEffectiveCardPower(gd, adamaro)).isZero();
        assertThat(gqs.getEffectiveCardToughness(gd, adamaro)).isZero();
    }
}
