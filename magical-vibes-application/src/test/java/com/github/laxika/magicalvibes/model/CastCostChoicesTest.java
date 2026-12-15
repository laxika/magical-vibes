package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CastCostChoicesTest {

    private static final UUID FIRST = UUID.randomUUID();
    private static final UUID SECOND = UUID.randomUUID();

    @Nested
    @DisplayName("Payments")
    class Payments {

        @Test
        @DisplayName("A payment naming nothing is dropped, so the choices equal none")
        void emptyPaymentsAreDropped() {
            CastCostChoices choices = CastCostChoices.naming(List.of(CostPayment.none(CostId.SACRIFICE),
                    CostPayment.none(CostId.GRAVEYARD_EXILE)));

            assertThat(choices.payments()).isEmpty();
            assertThat(choices).isEqualTo(CastCostChoices.NONE);
            assertThat(choices.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("The same payments in another order are the same choices")
        void orderDoesNotMatter() {
            CostPayment tap = CostPayment.permanent(CostId.ADDITIONAL_COST_SACRIFICE, FIRST);
            CostPayment discard = CostPayment.handCard(CostId.DISCARD, 1);

            assertThat(CastCostChoices.naming(List.of(tap, discard)))
                    .isEqualTo(CastCostChoices.naming(List.of(discard, tap)));
        }

        @Test
        @DisplayName("A cost the choices don't name reads as a payment naming nothing")
        void unnamedCostReadsEmpty() {
            assertThat(CastCostChoices.NONE.payment(CostId.SACRIFICE)).isEqualTo(CostPayment.none(CostId.SACRIFICE));
        }

        @Test
        @DisplayName("With replaces the payment of the same cost and leaves the others")
        void withReplaces() {
            CostPayment discard = CostPayment.handCard(CostId.DISCARD, 1);
            CastCostChoices choices = CastCostChoices.naming(List.of(
                    CostPayment.permanent(CostId.ADDITIONAL_COST_SACRIFICE, FIRST), discard))
                    .with(CostPayment.permanent(CostId.ADDITIONAL_COST_SACRIFICE, SECOND));

            assertThat(choices.payment(CostId.ADDITIONAL_COST_SACRIFICE).permanentIds()).containsExactly(SECOND);
            assertThat(choices.payment(CostId.DISCARD)).isEqualTo(discard);
            assertThat(choices.with(null)).isEqualTo(choices);
        }

        @Test
        @DisplayName("Discarding names only the discarded hand card, and nothing for none")
        void discarding() {
            assertThat(CastCostChoices.discarding(2).payment(CostId.DISCARD).handCardIndex()).isEqualTo(2);
            assertThat(CastCostChoices.discarding(null)).isEqualTo(CastCostChoices.NONE);
        }
    }

    @Nested
    @DisplayName("Emptiness")
    class Emptiness {

        @Test
        @DisplayName("Any announced cost choice makes the choices non-empty")
        void anyChoiceCounts() {
            assertThat(CastCostChoices.discarding(0).isEmpty()).isFalse();
            assertThat(new CastCostChoices(List.of(), true, false, List.of(), null).isEmpty()).isFalse();
            assertThat(CastCostChoices.paying(true, List.of()).isEmpty()).isFalse();
            assertThat(CastCostChoices.paying(false, List.of("{1}")).isEmpty()).isFalse();
            assertThat(CastCostChoices.NONE.withModalXValue(2).isEmpty()).isFalse();
        }
    }
}
