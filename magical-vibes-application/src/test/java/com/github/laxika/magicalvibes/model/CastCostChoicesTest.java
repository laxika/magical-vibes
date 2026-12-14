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
            CostPayment tap = CostPayment.permanent(CostId.TAP, FIRST);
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
            CastCostChoices choices = CastCostChoices.naming(List.of(CostPayment.permanent(CostId.TAP, FIRST), discard))
                    .with(CostPayment.permanent(CostId.TAP, SECOND));

            assertThat(choices.payment(CostId.TAP).permanentIds()).containsExactly(SECOND);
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
    @DisplayName("Kicker and repeated payments")
    class KickerAndRepeated {

        @Test
        @DisplayName("Announcing the kicker files its objects under the kicker, whatever cost they came as")
        void withKickerFilesUnderKicker() {
            CastCostChoices choices = CastCostChoices.NONE.withKicker(CostPayment.permanent(CostId.SACRIFICE, FIRST));

            assertThat(choices.kicked()).isTrue();
            assertThat(choices.payment(CostId.KICKER).permanentIds()).containsExactly(FIRST);
            assertThat(choices.payment(CostId.SACRIFICE).isEmpty()).isTrue();
        }

        @Test
        @DisplayName("Announcing the kicker without objects names none")
        void withKickerWithoutObjects() {
            CastCostChoices choices = CastCostChoices.NONE.withKicker(null);

            assertThat(choices.kicked()).isTrue();
            assertThat(choices.payments()).isEmpty();
            assertThat(choices).isEqualTo(CastCostChoices.paying(true, List.of()));
        }

        @Test
        @DisplayName("Repeated payments file their objects under the repeated cost")
        void withRepeatedPaymentsFilesUnderRepeatedCost() {
            CastCostChoices choices = CastCostChoices.NONE.withRepeatedPayments(List.of("{2}", "{2}"),
                    CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of(0, 1)));

            assertThat(choices.repeatedAdditionalCosts()).containsExactly("{2}", "{2}");
            assertThat(choices.payment(CostId.REPEATED_COST).graveyardCardIndices()).containsExactly(0, 1);
            assertThat(choices.payment(CostId.GRAVEYARD_EXILE).isEmpty()).isTrue();
        }

        @Test
        @DisplayName("The kicker's own objects are read before the shared ones")
        void kickerObjectsWin() {
            CostPayment kicker = CostPayment.permanent(CostId.KICKER, SECOND);
            CastCostChoices choices = CastCostChoices.naming(List.of(CostPayment.permanent(CostId.SACRIFICE, FIRST),
                    kicker));

            assertThat(choices.kickerCostObjects()).isEqualTo(kicker);
        }

        @Test
        @DisplayName("Without objects of its own the kicker reads the sacrifice, discard and graveyard-exile choices")
        void kickerFallsBackToSharedPayments() {
            CastCostChoices choices = CastCostChoices.naming(List.of(CostPayment.permanent(CostId.SACRIFICE, FIRST),
                    CostPayment.permanents(CostId.TAP, List.of(SECOND)), CostPayment.handCard(CostId.DISCARD, 3),
                    CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of(4, 5))));

            assertThat(choices.kickerCostObjects())
                    .isEqualTo(CostPayment.of(CostId.KICKER, List.of(FIRST), List.of(3), List.of(4, 5)));
        }

        @Test
        @DisplayName("With no sacrifice named the kicker reads the tapped permanents")
        void kickerFallsBackToTap() {
            CastCostChoices choices = CastCostChoices.naming(
                    List.of(CostPayment.permanents(CostId.TAP, List.of(FIRST, SECOND))));

            assertThat(choices.kickerCostObjects().permanentIds()).containsExactly(FIRST, SECOND);
            assertThat(CastCostChoices.NONE.kickerCostObjects()).isEqualTo(CostPayment.none(CostId.KICKER));
        }
    }

    @Nested
    @DisplayName("Emptiness")
    class Emptiness {

        @Test
        @DisplayName("Any announced cost choice makes the choices non-empty")
        void anyChoiceCounts() {
            assertThat(CastCostChoices.discarding(0).isEmpty()).isFalse();
            assertThat(CastCostChoices.NONE.withLifePaid(true).isEmpty()).isFalse();
            assertThat(CastCostChoices.paying(true, List.of()).isEmpty()).isFalse();
            assertThat(CastCostChoices.paying(false, List.of("{1}")).isEmpty()).isFalse();
            assertThat(CastCostChoices.NONE.withModalXValue(2).isEmpty()).isFalse();
        }

        @Test
        @DisplayName("Chosen graveyard targets aren't a cost and leave the choices empty")
        void graveyardTargetsDoNotCount() {
            CastCostChoices choices = CastCostChoices.NONE.withChosenGraveyardTargetCardIds(List.of(FIRST));

            assertThat(choices.chosenGraveyardTargetCardIds()).containsExactly(FIRST);
            assertThat(choices.isEmpty()).isTrue();
        }
    }
}
