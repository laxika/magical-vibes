package com.github.laxika.magicalvibes.model.effect;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Repeatable additional costs")
class RepeatableAdditionalManaCostTest {

    @Test
    @DisplayName("Combined costs keep the cards each payment of each one takes")
    void combineKeepsEachOptionsCards() {
        RepeatableAdditionalManaCost combined = RepeatableAdditionalManaCost.combine(List.of(
                RepeatableAdditionalManaCost.graveyardExile(3),
                RepeatableAdditionalManaCost.withDiscard(List.of("{2}")),
                RepeatableAdditionalManaCost.multikicker(List.of("{1}{R}"))));

        List<String> payments = List.of("{0}", "{2}", "{1}{R}", "{0}");

        assertThat(combined.graveyardCards(payments)).isEqualTo(6);
        assertThat(combined.handCards(payments)).isEqualTo(1);
        assertThat(combined.multikickerPaymentCount(payments)).isEqualTo(1);
    }

    @Test
    @DisplayName("A payment beyond the times its option may be paid takes the cards of the next option of that mana cost")
    void paymentsFillOptionsInOrder() {
        RepeatableAdditionalManaCost combined = RepeatableAdditionalManaCost.combine(List.of(
                RepeatableAdditionalManaCost.singlePayment(List.of("{2}")),
                RepeatableAdditionalManaCost.withDiscard(List.of("{2}"))));

        assertThat(combined.handCards(List.of("{2}"))).isZero();
        assertThat(combined.handCards(List.of("{2}", "{2}", "{2}"))).isEqualTo(2);
    }

    @Test
    @DisplayName("No payments take no cards")
    void noPaymentsTakeNothing() {
        RepeatableAdditionalManaCost cost = RepeatableAdditionalManaCost.withDiscard(List.of("{2}"));

        assertThat(cost.handCards(null)).isZero();
        assertThat(cost.graveyardCards(List.of("{2}"))).isZero();
    }
}
