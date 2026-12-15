package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CastCostChoicesTest {

    @Nested
    @DisplayName("Repeated payments")
    class RepeatedPayments {

        @Test
        @DisplayName("No repeated payments reads as an empty list")
        void nullReadsEmpty() {
            assertThat(new CastCostChoices(false, false, null, null).repeatedAdditionalCosts()).isEmpty();
        }

        @Test
        @DisplayName("The repeated payments are copied, so a later change to the source list doesn't reach them")
        void copied() {
            List<String> repeated = new ArrayList<>(List.of("{1}"));
            CastCostChoices choices = CastCostChoices.paying(false, repeated);
            repeated.add("{2}");

            assertThat(choices.repeatedAdditionalCosts()).containsExactly("{1}");
        }
    }

    @Nested
    @DisplayName("Emptiness")
    class Emptiness {

        @Test
        @DisplayName("Nothing announced is empty")
        void noneIsEmpty() {
            assertThat(CastCostChoices.NONE.isEmpty()).isTrue();
            assertThat(CastCostChoices.paying(false, List.of())).isEqualTo(CastCostChoices.NONE);
        }

        @Test
        @DisplayName("Any announced cost choice makes the choices non-empty")
        void anyChoiceCounts() {
            assertThat(new CastCostChoices(true, false, List.of(), null).isEmpty()).isFalse();
            assertThat(CastCostChoices.paying(true, List.of()).isEmpty()).isFalse();
            assertThat(CastCostChoices.paying(false, List.of("{1}")).isEmpty()).isFalse();
            assertThat(CastCostChoices.NONE.withModalXValue(2).isEmpty()).isFalse();
        }

        @Test
        @DisplayName("Announcing a modal X keeps the other choices")
        void modalXKeepsTheRest() {
            CastCostChoices choices = new CastCostChoices(true, true, List.of("{1}"), null).withModalXValue(3);

            assertThat(choices).isEqualTo(new CastCostChoices(true, true, List.of("{1}"), 3));
        }
    }
}
