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

        assertThat(combined.paymentOptions()).extracting(RepeatableAdditionalManaCost.PaymentOption::graveyardCards)
                .containsExactly(3, 0, 0);
        assertThat(combined.paymentOptions()).extracting(RepeatableAdditionalManaCost.PaymentOption::handCards)
                .containsExactly(0, 1, 0);
        assertThat(combined.multikickerPaymentCount(payments)).isEqualTo(1);
    }
}
