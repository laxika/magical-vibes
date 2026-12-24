package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("One request to activate an activated ability")
class ActivationRequestTest {

    private static final UUID PERMANENT = UUID.randomUUID();
    private static final UUID FIRST = UUID.randomUUID();
    private static final UUID SECOND = UUID.randomUUID();
    private static final ActivationSource BATTLEFIELD = new ActivationSource.OnBattlefield(PERMANENT);

    @Nested
    @DisplayName("Defaults")
    class Defaults {

        @Test
        @DisplayName("A request announces nothing but its source and its first ability")
        void requestAnnouncesNothingElse() {
            ActivationRequest request = ActivationRequest.from(BATTLEFIELD).build();

            assertThat(request.source()).isEqualTo(BATTLEFIELD);
            assertThat(request.abilityIndex()).isZero();
            assertThat(request.xValue()).isNull();
            assertThat(request.targetId()).isNull();
            assertThat(request.targetZone()).isNull();
            assertThat(request.targetIds()).isEmpty();
            assertThat(request.damageAssignments()).isNull();
            assertThat(request.phyrexianLifeCount()).isNull();
            assertThat(request.opponentTargetChosen()).isFalse();
            assertThat(request.costPayments()).isEmpty();
            assertThat(request.chosenCounterTypes()).isEmpty();
            assertThat(request.paymentIntent()).isNull();
        }

        @Test
        @DisplayName("An ability index the wire leaves out is the first ability")
        void nullAbilityIndexIsFirst() {
            assertThat(ActivationRequest.from(BATTLEFIELD).abilityIndex(null).build().abilityIndex()).isZero();
            assertThat(ActivationRequest.from(BATTLEFIELD).abilityIndex(2).build().abilityIndex()).isEqualTo(2);
        }

        @Test
        @DisplayName("An X left unannounced reads as 0 but is told apart from an announced 0")
        void unannouncedXIsNotZero() {
            ActivationRequest none = ActivationRequest.from(BATTLEFIELD).build();
            ActivationRequest zero = ActivationRequest.from(BATTLEFIELD).xValue(0).build();

            assertThat(none.x()).isZero();
            assertThat(none.announcesX()).isFalse();
            assertThat(zero.x()).isZero();
            assertThat(zero.announcesX()).isTrue();
            assertThat(ActivationRequest.from(BATTLEFIELD).xValue(3).build().x()).isEqualTo(3);
        }

        @Test
        @DisplayName("A request needs the object whose ability it activates")
        void sourceIsRequired() {
            assertThatThrownBy(() -> ActivationRequest.from(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new ActivationRequest(null, 0, null, null, null, null, null, false, null,
                    null, null, null, null, null)).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("Normalization")
    class Normalization {

        @Test
        @DisplayName("Null lists are empty and a missing damage division stays missing")
        void nullListsAreEmpty() {
            ActivationRequest request = new ActivationRequest(BATTLEFIELD, 0, null, null, null, null, null, false,
                    null, null, null, null, null, null);

            assertThat(request.targetIds()).isEmpty();
            assertThat(request.costPayments()).isEmpty();
            assertThat(request.chosenCounterTypes()).isEmpty();
            assertThat(request.closedCosts()).isEmpty();
            assertThat(request.damageAssignments()).isNull();
        }

        @Test
        @DisplayName("The lists and the damage division are copies the caller can't change afterwards")
        void componentsAreUnmodifiableCopies() {
            List<UUID> targets = new ArrayList<>(List.of(FIRST));
            Map<UUID, Integer> damage = new HashMap<>(Map.of(FIRST, 2));
            List<CounterType> kinds = new ArrayList<>(List.of(CounterType.PLUS_ONE_PLUS_ONE));

            ActivationRequest request = ActivationRequest.from(BATTLEFIELD).targetIds(targets)
                    .damageAssignments(damage).chosenCounterTypes(kinds).build();
            targets.add(SECOND);
            damage.put(SECOND, 1);
            kinds.add(CounterType.MINUS_ONE_MINUS_ONE);

            assertThat(request.targetIds()).containsExactly(FIRST);
            assertThat(request.damageAssignments()).containsExactly(Map.entry(FIRST, 2));
            assertThat(request.chosenCounterTypes()).containsExactly(CounterType.PLUS_ONE_PLUS_ONE);
            assertThatThrownBy(() -> request.targetIds().add(SECOND))
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> request.damageAssignments().put(SECOND, 1))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("Payments are kept in key order, so two requests naming the same payments are equal")
        void paymentsAreOrdered() {
            CostPayment imposed = CostPayment.permanent(CostKey.of(CostKey.Group.IMPOSED, 0), FIRST);
            CostPayment discard = CostPayment.handCard(CostKey.ability(1), 0);
            CostPayment sacrifice = CostPayment.permanent(CostKey.ability(0), SECOND);

            ActivationRequest one = ActivationRequest.from(BATTLEFIELD)
                    .costPayments(List.of(imposed, discard, sacrifice)).build();
            ActivationRequest other = ActivationRequest.from(BATTLEFIELD)
                    .costPayments(List.of(sacrifice, imposed, discard)).build();

            assertThat(one.costPayments()).containsExactly(imposed, sacrifice, discard);
            assertThat(one).isEqualTo(other);
        }

        @Test
        @DisplayName("Two payments of one cost are refused")
        void duplicatePaymentsAreRefused() {
            assertThatThrownBy(() -> ActivationRequest.from(BATTLEFIELD).costPayments(List.of(
                    CostPayment.permanent(CostKey.ability(0), FIRST),
                    CostPayment.permanent(CostKey.ability(0), SECOND))).build())
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("ABILITY 0");
        }
        @Test
        @DisplayName("A closed cost is recorded once and kept by a copy of the request")
        void closedCostsAreKeptOnce() {
            ActivationRequest request = ActivationRequest.from(BATTLEFIELD)
                    .close(CostKey.ability(0)).close(CostKey.ability(0)).build();

            assertThat(request.closedCosts()).containsExactly(CostKey.ability(0));
            assertThat(request.closes(CostKey.ability(0))).isTrue();
            assertThat(request.closes(CostKey.ability(1))).isFalse();
            assertThat(request.toBuilder().build().closes(CostKey.ability(0))).isTrue();
        }
    }

    @Nested
    @DisplayName("Cost payments")
    class CostPayments {

        @Test
        @DisplayName("A cost the request names reads its entry, one it doesn't reads an empty payment")
        void paymentReadsTheEntry() {
            CostPayment exile = CostPayment.cardIds(CostKey.ability(0), List.of(FIRST, SECOND));

            ActivationRequest request = ActivationRequest.from(BATTLEFIELD).pay(exile).build();

            assertThat(request.payment(CostKey.ability(0))).isSameAs(exile);
            assertThat(request.names(CostKey.ability(0))).isTrue();
            assertThat(request.payment(CostKey.ability(1))).isEqualTo(CostPayment.none(CostKey.ability(1)));
            assertThat(request.names(CostKey.ability(1))).isFalse();
        }

        @Test
        @DisplayName("Paying a cost again replaces what was named for it")
        void payReplaces() {
            ActivationRequest request = ActivationRequest.from(BATTLEFIELD)
                    .pay(CostPayment.handCard(CostKey.ability(0), 1))
                    .pay(CostPayment.handCard(CostKey.ability(0), 3))
                    .build();

            assertThat(request.payment(CostKey.ability(0)).handCardIndices()).containsExactly(3);
        }

        @Test
        @DisplayName("Paying more adds to what was named for the cost, one object at a time")
        void payMoreAdds() {
            ActivationRequest request = ActivationRequest.from(BATTLEFIELD)
                    .payMore(CostPayment.handCard(CostKey.ability(0), 1))
                    .payMore(CostPayment.handCard(CostKey.ability(0), 3))
                    .build();

            assertThat(request.payment(CostKey.ability(0)).handCardIndices()).containsExactly(1, 3);
        }

        @Test
        @DisplayName("Paying nothing names nothing, and an empty payment announces its cost")
        void nullPaysNothingAndEmptyAnnounces() {
            CostKey lifeSide = CostKey.alternative(CostKey.Group.ABILITY, 0, 1);

            ActivationRequest request = ActivationRequest.from(BATTLEFIELD)
                    .pay(CostPayment.permanent(CostKey.ability(1), null))
                    .pay(CostPayment.none(lifeSide))
                    .build();

            assertThat(request.names(CostKey.ability(1))).isFalse();
            assertThat(request.names(lifeSide)).isTrue();
            assertThat(request.payment(lifeSide).isEmpty()).isTrue();
        }
    }

    @Nested
    @DisplayName("Rebuilding")
    class Rebuilding {

        @Test
        @DisplayName("A request rebuilt unchanged is equal to it")
        void toBuilderKeepsEveryComponent() {
            ActivationRequest request = ActivationRequest.from(new ActivationSource.InGraveyard(FIRST, SECOND))
                    .abilityIndex(1).xValue(2).targetId(FIRST).targetZone(Zone.GRAVEYARD)
                    .targetIds(List.of(FIRST, SECOND)).damageAssignments(Map.of(FIRST, 1, SECOND, 1))
                    .opponentTargetChosen(true).pay(CostPayment.graveyardCards(CostKey.ability(0), List.of(0, 2)))
                    .chosenCounterTypes(List.of(CounterType.PLUS_ONE_PLUS_ONE))
                    .paymentIntent(ManaPaymentIntent.unspecified())
                    .build();

            assertThat(request.toBuilder().build()).isEqualTo(request);
        }

        @Test
        @DisplayName("A stopped request made again with an answer keeps everything else")
        void answerKeepsTheRest() {
            ActivationRequest request = ActivationRequest.from(BATTLEFIELD).abilityIndex(1).targetId(FIRST).build();

            ActivationRequest answered = request.toBuilder()
                    .pay(CostPayment.handCard(CostKey.ability(0), 4)).build();

            assertThat(answered.abilityIndex()).isEqualTo(1);
            assertThat(answered.targetId()).isEqualTo(FIRST);
            assertThat(answered.payment(CostKey.ability(0)).handCardIndices()).containsExactly(4);
            assertThat(request.costPayments()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Sources")
    class Sources {

        @Test
        @DisplayName("Each source names the zone its ability is activated from")
        void sourcesNameTheirZone() {
            assertThat(BATTLEFIELD.zone()).isEqualTo(Zone.BATTLEFIELD);
            assertThat(new ActivationSource.InGraveyard(FIRST, SECOND).zone()).isEqualTo(Zone.GRAVEYARD);
            assertThat(new ActivationSource.InHand(FIRST, SECOND).zone()).isEqualTo(Zone.HAND);
            assertThat(new ActivationSource.InExile(SECOND).zone()).isEqualTo(Zone.EXILE);
            assertThat(new ActivationSource.OnStack(SECOND).zone()).isEqualTo(Zone.STACK);
            assertThat(new ActivationSource.InCommandZone(FIRST, SECOND).zone()).isEqualTo(Zone.COMMAND);
            assertThat(new ActivationSource.OfEmblem(FIRST, 0).zone()).isEqualTo(Zone.COMMAND);
            assertThat(new ActivationSource.InLibrary(FIRST, SECOND).zone()).isEqualTo(Zone.LIBRARY);
        }

        @Test
        @DisplayName("A source needs the ids that name its object")
        void sourceIdsAreRequired() {
            assertThatThrownBy(() -> new ActivationSource.OnBattlefield(null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new ActivationSource.InGraveyard(FIRST, null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new ActivationSource.OfEmblem(null, 0))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}
