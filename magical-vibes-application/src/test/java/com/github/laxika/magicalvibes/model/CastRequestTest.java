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

class CastRequestTest {

    private static final CostKey CASUALTY = CostKey.of(CostKey.Group.CASUALTY, 0);
    private static final CostKey CONSPIRE = CostKey.of(CostKey.Group.CONSPIRE, 0);

    @Test
    @DisplayName("Graveyard targets not asked for yet differ from none chosen")
    void graveyardTargetsKeepWhetherTheyWereAsked() {
        UUID chosen = UUID.randomUUID();

        assertThat(CastRequest.forCard(0).build().graveyardTargets()).isNull();
        assertThat(CastRequest.forCard(0).graveyardTargets(List.of(List.of())).build().toBuilder().build()
                .graveyardTargets()).containsExactly(List.of());
        assertThat(CastRequest.forCard(0).graveyardTargets(List.of(List.of(chosen))).build().answering(CastStep.X)
                .toBuilder().xValue(2).build().graveyardTargets()).containsExactly(List.of(chosen));
    }

    @Nested
    @DisplayName("Defaults")
    class Defaults {

        @Test
        @DisplayName("A request for a hand card announces nothing but the card")
        void handCardRequestAnnouncesNothingElse() {
            CastRequest request = CastRequest.forCard(2).build();

            assertThat(request.cardIndex()).isEqualTo(2);
            assertThat(request.cardId()).isNull();
            assertThat(request.xValue()).isZero();
            assertThat(request.modalXValue()).isNull();
            assertThat(request.targetId()).isNull();
            assertThat(request.targetIds()).isEmpty();
            assertThat(request.damageAssignments()).isNull();
            assertThat(request.forceAlternateCost()).isFalse();
            assertThat(request.adventure()).isFalse();
            assertThat(request.kicked()).isFalse();
            assertThat(request.buyback()).isFalse();
            assertThat(request.giftPromised()).isFalse();
            assertThat(request.waterbendPaid()).isNull();
            assertThat(request.costPayments()).isEmpty();
        }

        @Test
        @DisplayName("A request for a card by id names no index")
        void requestByIdNamesNoIndex() {
            UUID cardId = UUID.randomUUID();

            CastRequest request = CastRequest.forCard(cardId).build();

            assertThat(request.cardId()).isEqualTo(cardId);
            assertThat(request.cardIndex()).isEqualTo(-1);
        }

        @Test
        @DisplayName("A request naming no card names neither an index nor an id")
        void requestWithoutCardNamesNeither() {
            CastRequest request = CastRequest.builder().xValue(3).build();

            assertThat(request.cardIndex()).isEqualTo(-1);
            assertThat(request.cardId()).isNull();
            assertThat(request.xValue()).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("Normalization")
    class Normalization {

        @Test
        @DisplayName("A null list is an empty list")
        void nullListIsEmpty() {
            CastRequest request = CastRequest.forCard(0).targetIds(null).convokeCreatureIds(null)
                    .repeatedAdditionalCosts(null).costPayments(null).build();

            assertThat(request.targetIds()).isEmpty();
            assertThat(request.convokeCreatureIds()).isEmpty();
            assertThat(request.repeatedAdditionalCosts()).isEmpty();
            assertThat(request.costPayments()).isEmpty();
        }

        @Test
        @DisplayName("A null X is 0")
        void nullXIsZero() {
            assertThat(CastRequest.forCard(0).xValue(3).xValue(null).build().xValue()).isZero();
        }

        @Test
        @DisplayName("Damage assignments keep the difference between assigning nothing and an empty assignment")
        void damageAssignmentsKeepNullApartFromEmpty() {
            assertThat(CastRequest.forCard(0).build().damageAssignments()).isNull();
            assertThat(CastRequest.forCard(0).damageAssignments(Map.of()).build().damageAssignments())
                    .isNotNull().isEmpty();
        }

        @Test
        @DisplayName("Lists and maps are copied, so a later change to the caller's collection leaves the request alone")
        void collectionsAreCopied() {
            UUID first = UUID.randomUUID();
            List<UUID> targets = new ArrayList<>(List.of(first));
            Map<UUID, Integer> damage = new HashMap<>(Map.of(first, 2));

            CastRequest request = CastRequest.forCard(0).targetIds(targets).damageAssignments(damage).build();
            targets.add(UUID.randomUUID());
            damage.put(UUID.randomUUID(), 1);

            assertThat(request.targetIds()).containsExactly(first);
            assertThat(request.damageAssignments()).containsOnlyKeys(first);
            assertThatThrownBy(() -> request.targetIds().add(first))
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> request.damageAssignments().put(first, 3))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("A list may hold null elements")
        void listsMayHoldNullElements() {
            List<UUID> targets = new ArrayList<>();
            targets.add(null);

            assertThat(CastRequest.forCard(0).targetIds(targets).build().targetIds()).containsExactly((UUID) null);
        }
    }

    @Nested
    @DisplayName("Cost payments")
    class CostPayments {

        @Test
        @DisplayName("A cost's payment is read by its key, and a cost named by no payment names no object")
        void paymentIsReadByKey() {
            UUID casualty = UUID.randomUUID();
            CastRequest request = CastRequest.forCard(0)
                    .pay(CostPayment.permanents(CASUALTY, List.of(casualty))).build();

            assertThat(request.payment(CASUALTY).permanentIds()).containsExactly(casualty);
            assertThat(request.names(CASUALTY)).isTrue();
            assertThat(request.payment(CONSPIRE).isEmpty()).isTrue();
            assertThat(request.names(CONSPIRE)).isFalse();
        }

        @Test
        @DisplayName("Paying one cost twice names the objects of both payments")
        void payingOneCostTwiceNamesBoth() {
            UUID permanent = UUID.randomUUID();

            CostKey forage = CostKey.kicker(0);
            CastRequest request = CastRequest.forCard(0).pay(CostPayment.graveyardCards(forage, List.of(2)))
                    .pay(CostPayment.permanents(forage, List.of(permanent))).build();

            assertThat(request.payment(forage).graveyardCardIndices()).containsExactly(2);
            assertThat(request.payment(forage).permanentIds()).containsExactly(permanent);
        }

        @Test
        @DisplayName("Paying with a null payment names nothing")
        void nullPaymentNamesNothing() {
            CastRequest request = CastRequest.forCard(0).pay(CostPayment.permanent(CostKey.additional(0), null)).build();

            assertThat(request.costPayments()).isEmpty();
        }

        @Test
        @DisplayName("Paying with a payment naming no object names nothing, whatever cost it pays")
        void emptyPaymentNamesNothing() {
            CastRequest request = CastRequest.forCard(0).pay(CostPayment.permanents(CONSPIRE, List.of()))
                    .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of())).build();

            assertThat(request.names(CONSPIRE)).isFalse();
            assertThat(request.names(CostKey.additional(0))).isFalse();
            assertThat(request.costPayments()).isEmpty();
        }

        @Test
        @DisplayName("Announcing a cost keeps a payment of its key naming no object")
        void announcingKeepsAnEmptyKeyedPayment() {
            CostKey lifeSide = CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1);

            CastRequest request = CastRequest.forCard(0).announce(lifeSide).build();

            assertThat(request.names(lifeSide)).isTrue();
            assertThat(request.payment(lifeSide).isEmpty()).isTrue();
        }

        @Test
        @DisplayName("Announcing a cost whose objects are named keeps those objects")
        void announcingKeepsNamedObjects() {
            CostKey sacrificeSide = CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 0);
            UUID sacrificed = UUID.randomUUID();

            CastRequest request = CastRequest.forCard(0).pay(CostPayment.permanent(sacrificeSide, sacrificed))
                    .announce(sacrificeSide).build();

            assertThat(request.payment(sacrificeSide).permanentIds()).containsExactly(sacrificed);
        }

        @Test
        @DisplayName("A payment naming no object in the list given is kept, as it announces its cost")
        void listedEmptyPaymentIsKept() {
            CastRequest request = CastRequest.forCard(0).costPayments(List.of(
                    CostPayment.none(CostKey.additional(0)), CostPayment.none(CONSPIRE))).build();

            assertThat(request.costPayments())
                    .containsExactly(CostPayment.none(CostKey.additional(0)), CostPayment.none(CONSPIRE));
        }

        @Test
        @DisplayName("Requests naming the same payments in another order are equal")
        void paymentOrderDoesNotMatter() {
            UUID sacrificed = UUID.randomUUID();
            CostPayment sacrifice = CostPayment.permanent(CostKey.additional(0), sacrificed);
            CostPayment discard = CostPayment.handCard(CostKey.additional(1), 1);

            assertThat(CastRequest.forCard(0).pay(sacrifice).pay(discard).build())
                    .isEqualTo(CastRequest.forCard(0).pay(discard).pay(sacrifice).build());
        }

        @Test
        @DisplayName("Two payments for one cost in the list given are refused")
        void duplicatePaymentsAreRefused() {
            List<CostPayment> payments = List.of(CostPayment.handCard(CostKey.additional(0), 1),
                    CostPayment.handCard(CostKey.additional(0), 2));

            assertThatThrownBy(() -> CastRequest.forCard(0).costPayments(payments).build())
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Naming the payments replaces those named before")
        void costPaymentsReplacesEarlierPayments() {
            CastRequest request = CastRequest.forCard(0).pay(CostPayment.handCard(CostKey.additional(0), 1))
                    .costPayments(List.of(CostPayment.handCard(CostKey.alternativeCost(0), 2))).build();

            assertThat(request.names(CostKey.additional(0))).isFalse();
            assertThat(request.payment(CostKey.alternativeCost(0)).handCardIndex()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Builder")
    class Builder {

        @Test
        @DisplayName("toBuilder keeps every component")
        void toBuilderKeepsEveryComponent() {
            UUID target = UUID.randomUUID();
            CastRequest request = CastRequest.forCard(4).xValue(2).modalXValue(1).targetId(target)
                    .targetIds(List.of(target)).damageAssignments(Map.of(target, 2))
                    .forceAlternateCost(true).adventure(true).overloaded(true).castFaceDown(true)
                    .libraryOwnerId(UUID.randomUUID())
                    .convokeCreatureIds(List.of(UUID.randomUUID())).phyrexianLifeCount(1).waterbendPaid(true)
                    .pay(CostPayment.permanent(CostKey.additional(0), UUID.randomUUID()))
                    .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of(UUID.randomUUID())))
                    .pay(CostPayment.graveyardCards(CostKey.additional(1), List.of(1))).kicked(true)
                    .pay(CostPayment.handCard(CostKey.alternative(CostKey.Group.ADDITIONAL, 2, 0), 2))
                    .pay(CostPayment.handCards(CostKey.additional(3), List.of(3)))
                    .pay(CostPayment.permanents(CostKey.of(CostKey.Group.IMPOSED, 0), List.of(UUID.randomUUID())))
                    .pay(CostPayment.permanents(CostKey.additional(4), List.of(UUID.randomUUID())))
                    .repeatedAdditionalCosts(List.of("{1}")).buyback(true)
                    .pay(CostPayment.handCard(CostKey.alternativeCost(1), 5))
                    .pay(CostPayment.handCard(CostKey.additional(5), 6))
                    .pay(CostPayment.permanents(CostKey.additional(6), List.of(UUID.randomUUID())))
                    .pay(CostPayment.handCards(CostKey.additional(6), List.of(7)))
                    .beholdChosenSubtype(CardSubtype.ELF).chosenCreatureType(CardSubtype.GOBLIN)
                    .announce(CostKey.alternative(CostKey.Group.ADDITIONAL, 7, 1))
                    .chosenAdditionalCostObjectId(UUID.randomUUID())
                    .giftPromised(true).pay(CostPayment.permanents(CASUALTY, List.of(UUID.randomUUID())))
                    .pay(CostPayment.permanents(CONSPIRE, List.of(UUID.randomUUID())))
                    .pay(CostPayment.handCards(CostKey.of(CostKey.Group.SPLICE, 0), List.of(8)))
                    .pay(CostPayment.permanents(CostKey.of(CostKey.Group.SPLICE, 1),
                            List.of(UUID.randomUUID()))).chosenGraveyardType(CardType.CREATURE)
                    .pay(CostPayment.permanents(CostKey.permission(0), List.of(UUID.randomUUID())))
                    .pay(CostPayment.handCard(CostKey.permission(1), 9))
                    .pay(CostPayment.permanents(CostKey.permission(2), List.of(UUID.randomUUID()))).build();

            assertThat(request.toBuilder().build()).isEqualTo(request);
        }

        @Test
        @DisplayName("toBuilder changes only the components set on it")
        void toBuilderChangesOnlyWhatIsSet() {
            CastRequest request = CastRequest.forCard(1).xValue(3).kicked(true).build();

            CastRequest retargeted = request.toBuilder().targetId(UUID.randomUUID()).build();

            assertThat(retargeted.cardIndex()).isEqualTo(1);
            assertThat(retargeted.xValue()).isEqualTo(3);
            assertThat(retargeted.kicked()).isTrue();
            assertThat(retargeted.targetId()).isNotNull();
            assertThat(request.targetId()).isNull();
        }
    }

    @Nested
    @DisplayName("Stopped hand cast")
    class StoppedHandCast {

        private final Player player = new Player(UUID.randomUUID(), "caster");
        private final UUID cardId = UUID.randomUUID();
        private final UUID libraryOwnerId = UUID.randomUUID();
        private final GameData.SpellCastReplay replay = new GameData.SpellCastReplay(player,
                CastRequest.forCard(0).xValue(2).kicked(true).build(), cardId, null, null,
                new CastSource.LibraryTop(libraryOwnerId), "alternative", true, null);

        @Test
        @DisplayName("New targets replace the request's targets and keep everything else")
        void withTargetsKeepsTheRest() {
            UUID target = UUID.randomUUID();
            UUID other = UUID.randomUUID();

            GameData.SpellCastReplay retargeted = replay.withTargets(target, List.of(other));

            assertThat(retargeted.request().targetId()).isEqualTo(target);
            assertThat(retargeted.request().targetIds()).containsExactly(other);
            assertThat(retargeted.request().xValue()).isEqualTo(2);
            assertThat(retargeted.request().kicked()).isTrue();
            assertThat(retargeted.castCardId()).isEqualTo(cardId);
            assertThat(retargeted.alternativeCostId()).isEqualTo("alternative");
            assertThat(retargeted.castSource()).isEqualTo(new CastSource.LibraryTop(libraryOwnerId));
            assertThat(retargeted.grantedAdventure()).isTrue();
        }

        @Test
        @DisplayName("A changed request replaces the request and keeps where and how the spell is cast")
        void withRequestKeepsTheRest() {
            CastRequest changed = replay.request().toBuilder().chosenCounterTypes(List.of(CounterType.STUN)).build();

            GameData.SpellCastReplay replaced = replay.withRequest(changed);

            assertThat(replaced.request().chosenCounterTypes()).containsExactly(CounterType.STUN);
            assertThat(replaced.request().kicked()).isTrue();
            assertThat(replaced.castCardId()).isEqualTo(cardId);
            assertThat(replaced.castSource()).isEqualTo(new CastSource.LibraryTop(libraryOwnerId));
            assertThat(replaced.alternativeCostId()).isEqualTo("alternative");
        }

        @Test
        @DisplayName("The opponent who chose the target stays named as the cast is made again with another answer")
        void theOpponentWhoChoseTheTargetIsKept() {
            UUID opponent = UUID.randomUUID();

            GameData.SpellCastReplay chosen = replay.withRequest(
                    replay.request().toBuilder().targetChoosingOpponentId(opponent).build());

            assertThat(chosen.withRequest(chosen.request().toBuilder().kicked(false).build()).request()
                    .targetChoosingOpponentId()).isEqualTo(opponent);
            assertThat(replay.request().targetChoosingOpponentId()).isNull();
        }
    }
}
