package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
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
            CostPayment payment = new CostPayment(CostId.IMPOSED_SACRIFICE, null, null, null);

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

            CostPayment payment = CostPayment.permanents(CostId.CONSPIRE, permanents);
            permanents.add(SECOND);

            assertThat(payment.permanentIds()).containsExactly(FIRST);
            assertThatThrownBy(() -> payment.permanentIds().add(SECOND))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("Each factory fills its own slot")
        void factoriesFillTheirSlot() {
            assertThat(CostPayment.permanent(CostId.IMPOSED_SACRIFICE, FIRST).permanentIds()).containsExactly(FIRST);
            assertThat(CostPayment.permanents(CostId.CONSPIRE, List.of(FIRST, SECOND)).permanentIds())
                    .containsExactly(FIRST, SECOND);
            assertThat(CostPayment.handCard(CostId.SPLICE, 3).handCardIndices()).containsExactly(3);
            assertThat(CostPayment.handCards(CostId.SPLICE, List.of(1, 2)).handCardIndices()).containsExactly(1, 2);
            assertThat(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 4)).graveyardCardIndices())
                    .containsExactly(0, 4);
            assertThat(CostPayment.of(CostKey.kicker(0), List.of(FIRST), List.of(1), List.of(2)))
                    .isEqualTo(new CostPayment(CostKey.kicker(0), List.of(FIRST), List.of(1), List.of(2)));
        }

        @Test
        @DisplayName("A factory given nothing to name returns no payment")
        void factoriesReturnNullForNull() {
            assertThat(CostPayment.permanent(CostId.IMPOSED_SACRIFICE, null)).isNull();
            assertThat(CostPayment.permanents(CostId.CONSPIRE, null)).isNull();
            assertThat(CostPayment.handCard(CostId.SPLICE, null)).isNull();
            assertThat(CostPayment.handCards(CostId.SPLICE, null)).isNull();
            assertThat(CostPayment.graveyardCards(CostKey.additional(0), null)).isNull();
        }

        @Test
        @DisplayName("An empty list still makes a payment that names nothing")
        void emptyListMakesEmptyPayment() {
            CostPayment payment = CostPayment.graveyardCards(CostKey.additional(0), List.of());

            assertThat(payment).isEqualTo(CostPayment.none(CostKey.additional(0)));
            assertThat(payment.isEmpty()).isTrue();
        }
    }

    @Nested
    @DisplayName("Reading one object")
    class ReadingOneObject {

        @Test
        @DisplayName("The one permanent and hand card are read when exactly one is named")
        void readsTheOnlyObject() {
            CostPayment payment = CostPayment.of(CostId.SPLICE, List.of(FIRST), List.of(5), List.of());

            assertThat(payment.permanentId()).isEqualTo(FIRST);
            assertThat(payment.handCardIndex()).isEqualTo(5);
        }

        @Test
        @DisplayName("No single object is read when none or several are named")
        void noSingleObjectWhenNoneOrSeveral() {
            CostPayment several = CostPayment.of(CostId.SPLICE, List.of(FIRST, SECOND), List.of(1, 2), null);

            assertThat(several.permanentId()).isNull();
            assertThat(several.handCardIndex()).isNull();
            assertThat(CostPayment.none(CostId.SPLICE).permanentId()).isNull();
            assertThat(CostPayment.none(CostId.SPLICE).handCardIndex()).isNull();
        }

        @Test
        @DisplayName("A payment names something as soon as any slot does")
        void notEmptyWithAnyObject() {
            assertThat(CostPayment.graveyardCards(CostKey.kicker(0), List.of(0)).isEmpty()).isFalse();
            assertThat(CostPayment.handCard(CostKey.kicker(0), 0).isEmpty()).isFalse();
            assertThat(CostPayment.permanent(CostKey.kicker(0), FIRST).isEmpty()).isFalse();
        }

        @Test
        @DisplayName("A payment moved to another cost names the same objects")
        void asKeepsObjects() {
            CostPayment payment = CostPayment.of(CostId.SPLICE, List.of(FIRST), List.of(1), List.of());

            assertThat(payment.as(CostKey.additional(0)))
                    .isEqualTo(CostPayment.of(CostKey.additional(0), List.of(FIRST), List.of(1), List.of()));
            assertThat(CostPayment.permanent(CostId.CASUALTY, FIRST).as(CostId.CONSPIRE))
                    .isEqualTo(CostPayment.permanent(CostId.CONSPIRE, FIRST));
        }
    }

    @Nested
    @DisplayName("Payment lists")
    class PaymentLists {

        @Test
        @DisplayName("Normalizing sorts the payments by cost, whatever order they came in")
        void normalizeSortsByCost() {
            CostPayment kicker = CostPayment.permanent(CostKey.kicker(0), FIRST);
            CostPayment sacrifice = CostPayment.permanent(CostId.IMPOSED_SACRIFICE, SECOND);
            CostPayment discard = CostPayment.handCard(CostKey.additional(0), 0);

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
            assertThatThrownBy(() -> CostPayment.normalize(Arrays.asList(CostPayment.none(CostId.CONSPIRE), null)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> CostPayment.normalize(List.of(CostPayment.permanent(CostId.CONSPIRE, FIRST),
                    CostPayment.permanent(CostId.CONSPIRE, SECOND))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("CONSPIRE");
        }

        @Test
        @DisplayName("Dropping empties keeps the payments that name something and the costs asked to be kept")
        void dropEmptyKeepsNamedAndKept() {
            CostPayment tap = CostPayment.permanent(CostId.CONSPIRE, FIRST);
            List<CostPayment> payments = List.of(CostPayment.none(CostId.IMPOSED_SACRIFICE), tap,
                    CostPayment.none(CostId.CASUALTY));

            assertThat(CostPayment.dropEmpty(payments)).containsExactly(tap);
            assertThat(CostPayment.dropEmpty(payments, CostId.CASUALTY))
                    .containsExactly(tap, CostPayment.none(CostId.CASUALTY));
        }

        @Test
        @DisplayName("Finding reads the entry of a cost, or nothing when there is none")
        void findReadsEntry() {
            CostPayment tap = CostPayment.permanent(CostId.CONSPIRE, FIRST);

            assertThat(CostPayment.find(List.of(tap), CostId.CONSPIRE)).isSameAs(tap);
            assertThat(CostPayment.find(List.of(tap), CostId.CASUALTY)).isNull();
            assertThat(CostPayment.findOrEmpty(List.of(tap), CostId.CASUALTY))
                    .isEqualTo(CostPayment.none(CostId.CASUALTY));
        }

        @Test
        @DisplayName("With replaces the entry of the same cost and adds a new one at the end")
        void withReplacesOrAdds() {
            CostPayment tap = CostPayment.permanent(CostId.CONSPIRE, FIRST);
            CostPayment discard = CostPayment.handCard(CostId.SPLICE, 0);
            CostPayment otherTap = CostPayment.permanent(CostId.CONSPIRE, SECOND);

            assertThat(CostPayment.with(List.of(tap, discard), otherTap)).containsExactly(otherTap, discard);
            assertThat(CostPayment.with(List.of(tap), discard)).containsExactly(tap, discard);
            assertThat(CostPayment.with(List.of(tap), null)).containsExactly(tap);
        }

        @Test
        @DisplayName("Adding joins the objects of the same cost into one entry")
        void addingMerges() {
            List<CostPayment> payments = CostPayment.adding(List.of(),
                    CostPayment.permanent(CostId.SPLICE, FIRST));
            payments = CostPayment.adding(payments, CostPayment.handCard(CostId.SPLICE, 2));
            payments = CostPayment.adding(payments, CostPayment.permanent(CostId.SPLICE, SECOND));

            assertThat(payments).containsExactly(
                    CostPayment.of(CostId.SPLICE, List.of(FIRST, SECOND), List.of(2), List.of()));
            assertThat(CostPayment.adding(payments, null)).isSameAs(payments);
        }
    }

    @Nested
    @DisplayName("What a cost takes")
    class WhatACostTakes {

        @ParameterizedTest(name = "{0}")
        @EnumSource(CostId.class)
        @DisplayName("Every cost takes some object, and a payment of it may name none")
        void everyCostTakesSomething(CostId costId) {
            assertThat(List.of(costId.permanents(), costId.handCards(), costId.graveyardCards()))
                    .anyMatch(takes -> takes != Takes.NONE);
            assertThat(CostPayment.none(costId).isEmpty()).isTrue();
        }

        @Test
        @DisplayName("A payment naming objects in a slot its cost takes none of is refused")
        void otherSlotRefused() {
            assertThatThrownBy(() -> CostPayment.handCard(CostId.CONSPIRE, 0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("CONSPIRE").hasMessageContaining("no hand card");
            assertThatThrownBy(() -> CostPayment.graveyardCards(CostId.SPLICE, List.of(0)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("no graveyard card");
        }

        @Test
        @DisplayName("Moving a payment to a cost that doesn't take its objects is refused")
        void asRefusesMisfit() {
            CostPayment spliced = CostPayment.handCards(CostId.SPLICE, List.of(0, 1));

            assertThat(spliced.as(CostKey.additional(0)).handCardIndices()).containsExactly(0, 1);
            assertThatThrownBy(() -> spliced.as(CostId.CONSPIRE)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Cost keys")
    class CostKeys {

        private final CostKey kicker = CostKey.of(CostKey.Group.KICKER, 0);
        private final CostKey firstAdditional = CostKey.of(CostKey.Group.ADDITIONAL, 0);
        private final CostKey secondAdditional = CostKey.of(CostKey.Group.ADDITIONAL, 1);
        private final CostKey discardSide = CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1);

        @Test
        @DisplayName("A key names its group and part, and the side of an \"[A] or [B]\" cost only when given one")
        void factoriesNameTheirParts() {
            assertThat(kicker).isEqualTo(new CostKey(CostKey.Group.KICKER, 0, -1));
            assertThat(kicker.choosesAlternative()).isFalse();
            assertThat(discardSide.alternative()).isEqualTo(1);
            assertThat(discardSide.choosesAlternative()).isTrue();
            assertThat(discardSide).hasToString("ADDITIONAL 0 (alternative 1)");
            assertThat(kicker).hasToString("KICKER 0");
        }

        @Test
        @DisplayName("A key without a group, with a negative part or an alternative below -1 is refused")
        void invalidKeysRefused() {
            assertThatThrownBy(() -> new CostKey(null, 0, -1)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> CostKey.of(CostKey.Group.KICKER, -1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new CostKey(CostKey.Group.KICKER, 0, -2))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> CostKey.alternative(CostKey.Group.ADDITIONAL, 0, -1))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A keyed payment may name any objects when made, its cost checking them when the cast is")
        void keyedPaymentNotCheckedAtConstruction() {
            CostPayment payment = CostPayment.of(kicker, List.of(FIRST, SECOND), List.of(1, 2), List.of(3));

            assertThat(payment.permanentIds()).containsExactly(FIRST, SECOND);
            assertThat(payment.handCardIndices()).containsExactly(1, 2);
            assertThat(payment.graveyardCardIndices()).containsExactly(3);
        }

        @Test
        @DisplayName("A payment that doesn't fit what its cost takes is refused by the cost's check")
        void requireFitsRefusesMisfit() {
            CostPayment payment = CostPayment.permanents(kicker, List.of(FIRST, SECOND));

            payment.requireFits(Takes.ANY, Takes.NONE, Takes.NONE);
            assertThatThrownBy(() -> payment.requireFits(Takes.ONE, Takes.NONE, Takes.NONE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("The cost KICKER 0 takes one permanent, not 2");
            assertThatThrownBy(() -> CostPayment.handCard(kicker, 0).requireFits(Takes.ANY, Takes.NONE, Takes.ANY))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("The cost KICKER 0 takes no hand card");
        }

        @Test
        @DisplayName("Normalizing puts the ids first, then the keys by group, part and side")
        void normalizeOrdersIdsThenKeys() {
            CostPayment sacrifice = CostPayment.permanent(CostId.IMPOSED_SACRIFICE, FIRST);
            CostPayment kicked = CostPayment.permanent(kicker, FIRST);
            CostPayment first = CostPayment.permanent(firstAdditional, SECOND);
            CostPayment second = CostPayment.permanent(secondAdditional, SECOND);
            CostPayment side = CostPayment.handCard(discardSide, 0);

            assertThat(CostPayment.normalize(List.of(kicked, side, second, sacrifice, first)))
                    .containsExactly(sacrifice, first, side, second, kicked)
                    .isEqualTo(CostPayment.normalize(List.of(first, kicked, sacrifice, second, side)));
        }

        @Test
        @DisplayName("Two payments of one key are refused, payments of two keys aren't")
        void normalizeRefusesDuplicateKeys() {
            assertThatThrownBy(() -> CostPayment.normalize(List.of(CostPayment.permanent(kicker, FIRST),
                    CostPayment.permanent(CostKey.of(CostKey.Group.KICKER, 0), SECOND))))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("KICKER 0");
            assertThat(CostPayment.normalize(List.of(CostPayment.permanent(firstAdditional, FIRST),
                    CostPayment.permanent(secondAdditional, SECOND)))).hasSize(2);
        }

        @Test
        @DisplayName("Finding, replacing, adding, moving and dropping work for keyed payments as for ids")
        void listOperationsWorkForKeys() {
            CostPayment kicked = CostPayment.permanent(kicker, FIRST);
            CostPayment tap = CostPayment.permanent(CostId.CONSPIRE, FIRST);
            List<CostPayment> payments = List.of(tap, kicked);

            assertThat(CostPayment.find(payments, CostKey.of(CostKey.Group.KICKER, 0))).isSameAs(kicked);
            assertThat(CostPayment.find(payments, firstAdditional)).isNull();
            assertThat(CostPayment.findOrEmpty(payments, firstAdditional)).isEqualTo(CostPayment.none(firstAdditional));
            assertThat(CostPayment.with(payments, CostPayment.permanent(kicker, SECOND)))
                    .containsExactly(tap, CostPayment.permanent(kicker, SECOND));
            assertThat(CostPayment.adding(payments, CostPayment.handCard(kicker, 2)))
                    .containsExactly(tap, CostPayment.of(kicker, List.of(FIRST), List.of(2), List.of()));
            assertThat(tap.as(kicker)).isEqualTo(kicked);
            assertThat(kicked.as(CostId.CONSPIRE)).isEqualTo(tap);
            assertThat(CostPayment.dropEmpty(List.of(CostPayment.none(kicker), CostPayment.none(firstAdditional),
                    tap), firstAdditional)).containsExactly(CostPayment.none(firstAdditional), tap);
        }

        @Test
        @DisplayName("A wire value names an id by its name and a key by its components")
        void costRefFromWireValue() {
            assertThat(CostRef.fromJson("CASUALTY")).isEqualTo(CostId.CASUALTY);
            assertThat(CostRef.fromJson(Map.of("group", "KICKER", "part", 2)))
                    .isEqualTo(CostKey.of(CostKey.Group.KICKER, 2));
            assertThat(CostRef.fromJson(Map.of("group", "ADDITIONAL", "part", 0, "alternative", 1)))
                    .isEqualTo(discardSide);
            assertThatThrownBy(() -> CostRef.fromJson(Map.of("group", "KICKER")))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> CostRef.fromJson(Map.of("part", 0)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> CostRef.fromJson(3)).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
