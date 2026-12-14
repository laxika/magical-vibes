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
            assertThat(request.fromGraveyard()).isFalse();
            assertThat(request.forceAlternateCost()).isFalse();
            assertThat(request.adventure()).isFalse();
            assertThat(request.kicked()).isFalse();
            assertThat(request.buyback()).isFalse();
            assertThat(request.giftPromised()).isFalse();
            assertThat(request.waterbendPaid()).isNull();
            assertThat(request.payLifeForAdditionalCost()).isNull();
            assertThat(request.exileGraveyardCardIndices()).isNull();
            assertThat(request.additionalCostSacrificePermanentIds()).isEmpty();
            assertThat(request.casualtyCreatureIds()).isEmpty();
            assertThat(request.costChoices()).isEqualTo(CastCostChoices.NONE);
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
                    .casualtyCreatureIds(null).repeatedAdditionalCosts(null).tapPermanentIds(null)
                    .counterCostPermanentIds(null).costChoices(null).build();

            assertThat(request.targetIds()).isEmpty();
            assertThat(request.convokeCreatureIds()).isEmpty();
            assertThat(request.casualtyCreatureIds()).isEmpty();
            assertThat(request.repeatedAdditionalCosts()).isEmpty();
            assertThat(request.tapPermanentIds()).isEmpty();
            assertThat(request.counterCostPermanentIds()).isEmpty();
            assertThat(request.costChoices()).isEqualTo(CastCostChoices.NONE);
        }

        @Test
        @DisplayName("A null X, as a wire request naming no X sends, is 0")
        void nullXIsZero() {
            assertThat(CastRequest.forCard(0).xValue(3).xValue(null).build().xValue()).isZero();
        }

        @Test
        @DisplayName("Graveyard cards to exile keep the difference between naming none and naming an empty list")
        void exileGraveyardCardIndicesKeepNullApartFromEmpty() {
            assertThat(CastRequest.forCard(0).exileGraveyardCardIndices(null).build().exileGraveyardCardIndices())
                    .isNull();
            assertThat(CastRequest.forCard(0).exileGraveyardCardIndices(List.of()).build()
                    .exileGraveyardCardIndices()).isNotNull().isEmpty();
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
    @DisplayName("Waterbend")
    class Waterbend {

        @Test
        @DisplayName("Saying nothing pays waterbend only when the request names permanents to tap for it")
        void unsaidWaterbendFollowsTheNamedPermanents() {
            assertThat(CastRequest.forCard(0).build().paysWaterbend()).isFalse();
            assertThat(CastRequest.forCard(0).additionalCostSacrificePermanentIds(List.of(UUID.randomUUID())).build()
                    .paysWaterbend()).isTrue();
        }

        @Test
        @DisplayName("An explicit answer wins over the named permanents")
        void explicitAnswerWins() {
            assertThat(CastRequest.forCard(0).additionalCostSacrificePermanentIds(List.of(UUID.randomUUID()))
                    .waterbendPaid(false).build().paysWaterbend()).isFalse();
            assertThat(CastRequest.forCard(0).waterbendPaid(true).build().paysWaterbend()).isTrue();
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
                    .targetIds(List.of(target)).damageAssignments(Map.of(target, 2)).fromGraveyard(true)
                    .forceAlternateCost(true).adventure(true).overloaded(true).castFaceDown(true)
                    .flashforwardCast(true).libraryOwnerId(UUID.randomUUID())
                    .convokeCreatureIds(List.of(UUID.randomUUID())).phyrexianLifeCount(1).waterbendPaid(true)
                    .sacrificePermanentId(UUID.randomUUID())
                    .alternateCostSacrificePermanentIds(List.of(UUID.randomUUID()))
                    .exileGraveyardCardIndices(List.of(1)).kicked(true).discardHandCardIndex(2)
                    .discardHandCardIndices(List.of(3)).imposedSacrificePermanentIds(List.of(UUID.randomUUID()))
                    .additionalCostSacrificePermanentIds(List.of(UUID.randomUUID()))
                    .repeatedAdditionalCosts(List.of("{1}")).buyback(true).alternativeCostDiscardHandCardIndex(5)
                    .beholdPermanentId(UUID.randomUUID()).beholdHandCardIndex(6)
                    .beholdPermanentIds(List.of(UUID.randomUUID())).beholdHandCardIndices(List.of(7))
                    .beholdChosenSubtype(CardSubtype.ELF).chosenCreatureType(CardSubtype.GOBLIN)
                    .payLifeForAdditionalCost(true).chosenAdditionalCostObjectId(UUID.randomUUID())
                    .giftPromised(true).casualtyCreatureIds(List.of(UUID.randomUUID()))
                    .conspireCreatureIds(List.of(UUID.randomUUID())).spliceHandCardIndices(List.of(8))
                    .spliceCostPermanentIds(List.of(UUID.randomUUID())).chosenGraveyardType(CardType.CREATURE)
                    .tapPermanentIds(List.of(UUID.randomUUID())).retraceDiscardHandCardIndex(9)
                    .counterCostPermanentIds(List.of(UUID.randomUUID()))
                    .costChoices(CastCostChoices.discarding(1)).build();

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
        private final GameData.SpellCastReplay replay = new GameData.SpellCastReplay(player,
                CastRequest.forCard(0).xValue(2).kicked(true).build(), cardId, null, null, null, "alternative",
                true, null);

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
            assertThat(retargeted.grantedAdventure()).isTrue();
        }

        @Test
        @DisplayName("Stamping the opponent who chose the target keeps the request")
        void withOpponentChosenTargetPlayerKeepsTheRequest() {
            UUID opponent = UUID.randomUUID();

            GameData.SpellCastReplay stamped = replay.withOpponentChosenTargetPlayerId(opponent);

            assertThat(stamped.opponentChosenTargetPlayerId()).isEqualTo(opponent);
            assertThat(stamped.request()).isEqualTo(replay.request());
            assertThat(stamped.castCardId()).isEqualTo(cardId);
        }
    }
}
