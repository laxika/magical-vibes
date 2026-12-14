package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CostPaymentTest {

    private static final UUID FIRST = UUID.randomUUID();
    private static final UUID SECOND = UUID.randomUUID();

    @Nested
    @DisplayName("Construction")
    class Construction {

        @Test
        @DisplayName("Null lists name no object")
        void nullListsAreEmpty() {
            CostPayment payment = new CostPayment(CostId.SACRIFICE, null, null, null);

            assertThat(payment.permanentIds()).isEmpty();
            assertThat(payment.handCardIndices()).isEmpty();
            assertThat(payment.graveyardCardIndices()).isEmpty();
            assertThat(payment.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("A payment needs the cost it pays")
        void costIdIsRequired() {
            assertThatThrownBy(() -> new CostPayment(null, List.of(), List.of(), List.of()))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("The lists are copies the caller can't change afterwards")
        void listsAreUnmodifiableCopies() {
            List<UUID> permanents = new ArrayList<>(List.of(FIRST));

            CostPayment payment = CostPayment.permanents(CostId.TAP, permanents);
            permanents.add(SECOND);

            assertThat(payment.permanentIds()).containsExactly(FIRST);
            assertThatThrownBy(() -> payment.permanentIds().add(SECOND))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("Each factory fills its own slot")
        void factoriesFillTheirSlot() {
            assertThat(CostPayment.permanent(CostId.SACRIFICE, FIRST).permanentIds()).containsExactly(FIRST);
            assertThat(CostPayment.permanents(CostId.TAP, List.of(FIRST, SECOND)).permanentIds())
                    .containsExactly(FIRST, SECOND);
            assertThat(CostPayment.handCard(CostId.DISCARD, 3).handCardIndices()).containsExactly(3);
            assertThat(CostPayment.handCards(CostId.DISCARDS, List.of(1, 2)).handCardIndices()).containsExactly(1, 2);
            assertThat(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of(0, 4)).graveyardCardIndices())
                    .containsExactly(0, 4);
            assertThat(CostPayment.of(CostId.KICKER, List.of(FIRST), List.of(1), List.of(2)))
                    .isEqualTo(new CostPayment(CostId.KICKER, List.of(FIRST), List.of(1), List.of(2)));
        }

        @Test
        @DisplayName("A factory given nothing to name returns no payment")
        void factoriesReturnNullForNull() {
            assertThat(CostPayment.permanent(CostId.SACRIFICE, null)).isNull();
            assertThat(CostPayment.permanents(CostId.TAP, null)).isNull();
            assertThat(CostPayment.handCard(CostId.DISCARD, null)).isNull();
            assertThat(CostPayment.handCards(CostId.DISCARDS, null)).isNull();
            assertThat(CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, null)).isNull();
        }

        @Test
        @DisplayName("An empty list still makes a payment that names nothing")
        void emptyListMakesEmptyPayment() {
            CostPayment payment = CostPayment.graveyardCards(CostId.GRAVEYARD_EXILE, List.of());

            assertThat(payment).isEqualTo(CostPayment.none(CostId.GRAVEYARD_EXILE));
            assertThat(payment.isEmpty()).isTrue();
        }
    }

    @Nested
    @DisplayName("Reading one object")
    class ReadingOneObject {

        @Test
        @DisplayName("The one permanent and hand card are read when exactly one is named")
        void readsTheOnlyObject() {
            CostPayment payment = CostPayment.of(CostId.BEHOLD, List.of(FIRST), List.of(5), List.of());

            assertThat(payment.permanentId()).isEqualTo(FIRST);
            assertThat(payment.handCardIndex()).isEqualTo(5);
        }

        @Test
        @DisplayName("No single object is read when none or several are named")
        void noSingleObjectWhenNoneOrSeveral() {
            CostPayment several = CostPayment.of(CostId.BEHOLD_SELECTION, List.of(FIRST, SECOND), List.of(1, 2), null);

            assertThat(several.permanentId()).isNull();
            assertThat(several.handCardIndex()).isNull();
            assertThat(CostPayment.none(CostId.BEHOLD).permanentId()).isNull();
            assertThat(CostPayment.none(CostId.BEHOLD).handCardIndex()).isNull();
        }

        @Test
        @DisplayName("A payment names something as soon as any slot does")
        void notEmptyWithAnyObject() {
            assertThat(CostPayment.graveyardCards(CostId.KICKER, List.of(0)).isEmpty()).isFalse();
            assertThat(CostPayment.handCard(CostId.KICKER, 0).isEmpty()).isFalse();
            assertThat(CostPayment.permanent(CostId.KICKER, FIRST).isEmpty()).isFalse();
        }

        @Test
        @DisplayName("A payment moved to another cost names the same objects")
        void asKeepsObjects() {
            CostPayment payment = CostPayment.of(CostId.SACRIFICE, List.of(FIRST), List.of(1), List.of(2));

            assertThat(payment.as(CostId.KICKER))
                    .isEqualTo(CostPayment.of(CostId.KICKER, List.of(FIRST), List.of(1), List.of(2)));
        }
    }

    @Nested
    @DisplayName("Payment lists")
    class PaymentLists {

        @Test
        @DisplayName("Normalizing sorts the payments by cost, whatever order they came in")
        void normalizeSortsByCost() {
            CostPayment kicker = CostPayment.permanent(CostId.KICKER, FIRST);
            CostPayment sacrifice = CostPayment.permanent(CostId.SACRIFICE, SECOND);
            CostPayment discard = CostPayment.handCard(CostId.DISCARD, 0);

            assertThat(CostPayment.normalize(List.of(kicker, discard, sacrifice)))
                    .containsExactly(sacrifice, discard, kicker)
                    .isEqualTo(CostPayment.normalize(List.of(discard, sacrifice, kicker)));
        }

        @Test
        @DisplayName("Normalizing nothing gives an empty list")
        void normalizeNull() {
            assertThat(CostPayment.normalize(null)).isEmpty();
            assertThat(CostPayment.normalize(List.of())).isEmpty();
        }

        @Test
        @DisplayName("Normalizing refuses a missing entry and two payments of one cost")
        void normalizeRefusesNullAndDuplicates() {
            assertThatThrownBy(() -> CostPayment.normalize(Arrays.asList(CostPayment.none(CostId.TAP), null)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> CostPayment.normalize(List.of(CostPayment.permanent(CostId.TAP, FIRST),
                    CostPayment.permanent(CostId.TAP, SECOND))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("TAP");
        }

        @Test
        @DisplayName("Dropping empties keeps the payments that name something and the costs asked to be kept")
        void dropEmptyKeepsNamedAndKept() {
            CostPayment tap = CostPayment.permanent(CostId.TAP, FIRST);
            List<CostPayment> payments = List.of(CostPayment.none(CostId.SACRIFICE), tap,
                    CostPayment.none(CostId.GRAVEYARD_EXILE));

            assertThat(CostPayment.dropEmpty(payments)).containsExactly(tap);
            assertThat(CostPayment.dropEmpty(payments, CostId.GRAVEYARD_EXILE))
                    .containsExactly(tap, CostPayment.none(CostId.GRAVEYARD_EXILE));
        }

        @Test
        @DisplayName("Finding reads the entry of a cost, or nothing when there is none")
        void findReadsEntry() {
            CostPayment tap = CostPayment.permanent(CostId.TAP, FIRST);

            assertThat(CostPayment.find(List.of(tap), CostId.TAP)).isSameAs(tap);
            assertThat(CostPayment.find(List.of(tap), CostId.SACRIFICE)).isNull();
            assertThat(CostPayment.findOrEmpty(List.of(tap), CostId.SACRIFICE))
                    .isEqualTo(CostPayment.none(CostId.SACRIFICE));
        }

        @Test
        @DisplayName("With replaces the entry of the same cost and adds a new one at the end")
        void withReplacesOrAdds() {
            CostPayment tap = CostPayment.permanent(CostId.TAP, FIRST);
            CostPayment discard = CostPayment.handCard(CostId.DISCARD, 0);
            CostPayment otherTap = CostPayment.permanent(CostId.TAP, SECOND);

            assertThat(CostPayment.with(List.of(tap, discard), otherTap)).containsExactly(otherTap, discard);
            assertThat(CostPayment.with(List.of(tap), discard)).containsExactly(tap, discard);
            assertThat(CostPayment.with(List.of(tap), null)).containsExactly(tap);
        }

        @Test
        @DisplayName("Adding joins the objects of the same cost into one entry")
        void addingMerges() {
            List<CostPayment> payments = CostPayment.adding(List.of(), CostPayment.permanent(CostId.BEHOLD, FIRST));
            payments = CostPayment.adding(payments, CostPayment.handCard(CostId.BEHOLD, 2));
            payments = CostPayment.adding(payments, CostPayment.permanent(CostId.BEHOLD, SECOND));

            assertThat(payments).containsExactly(
                    CostPayment.of(CostId.BEHOLD, List.of(FIRST, SECOND), List.of(2), List.of()));
            assertThat(CostPayment.adding(payments, null)).isSameAs(payments);
        }
    }
}
