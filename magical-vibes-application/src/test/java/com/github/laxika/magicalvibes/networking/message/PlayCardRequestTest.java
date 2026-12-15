package com.github.laxika.magicalvibes.networking.message;

import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayCardRequestTest {

    private static final UUID FIRST = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID SECOND = UUID.fromString("66666666-7777-8888-9999-000000000000");

    @Nested
    @DisplayName("Building")
    class Building {

        @Test
        @DisplayName("A request for a card names nothing but the card")
        void forCardNamesOnlyTheCard() {
            PlayCardRequest request = PlayCardRequest.forCard(3).build();

            assertThat(request.cardIndex()).isEqualTo(3);
            assertThat(request.xValue()).isNull();
            assertThat(request.targetId()).isNull();
            assertThat(request.kicked()).isNull();
            assertThat(request.costPayments()).isEmpty();
            assertThat(PlayCardRequest.builder().build().cardIndex()).isZero();
        }

        @Test
        @DisplayName("Paying a cost twice joins its objects into one payment")
        void payMerges() {
            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .pay(CostPayment.permanent(CostId.BEHOLD_SELECTION, FIRST))
                    .pay(CostPayment.handCard(CostId.BEHOLD_SELECTION, 2))
                    .pay(null)
                    .build();

            assertThat(request.costPayments())
                    .containsExactly(CostPayment.of(CostId.BEHOLD_SELECTION, List.of(FIRST), List.of(2), List.of()));
        }

        @Test
        @DisplayName("Paying a second object for a cost that takes one is refused")
        void paySecondObjectOfOneObjectCostRefused() {
            PlayCardRequest.Builder builder = PlayCardRequest.forCard(0).pay(CostPayment.permanent(CostId.BEHOLD, FIRST));

            assertThatThrownBy(() -> builder.pay(CostPayment.handCard(CostId.BEHOLD, 2)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A payment named afterwards replaces the one of the same cost")
        void withPaymentReplaces() {
            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .pay(CostPayment.permanent(CostId.SPLICE, FIRST))
                    .pay(CostPayment.handCard(CostId.DISCARD, 1))
                    .build()
                    .withPayment(CostPayment.permanent(CostId.SPLICE, SECOND));

            assertThat(request.payment(CostId.SPLICE).permanentIds()).containsExactly(SECOND);
            assertThat(request.payment(CostId.DISCARD).handCardIndex()).isEqualTo(1);
            assertThat(request.withPayment(null)).isEqualTo(request);
        }

        @Test
        @DisplayName("Setting the payment list replaces every payment")
        void costPaymentsReplaces() {
            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .pay(CostPayment.permanent(CostId.SPLICE, FIRST))
                    .costPayments(List.of(CostPayment.handCard(CostId.DISCARD, 1)))
                    .build();

            assertThat(request.costPayments()).containsExactly(CostPayment.handCard(CostId.DISCARD, 1));
            assertThat(PlayCardRequest.forCard(0).costPayments(null).build().costPayments()).isEmpty();
        }

        @Test
        @DisplayName("A copy keeps every component, the payments too")
        void toBuilderKeepsEverything() {
            PlayCardRequest request = PlayCardRequest.forCard(4).xValue(2).targetId(FIRST).kicked(true)
                    .alternativeCostId("evoke").commandCardId(SECOND).plot(true)
                    .pay(CostPayment.permanent(CostId.SACRIFICE, FIRST)).build();

            assertThat(request.toBuilder().build()).isEqualTo(request);
            assertThat(request.withoutCommandSource().cardIndex()).isZero();
            assertThat(request.withoutCommandSource().commandCardId()).isNull();
            assertThat(request.withoutCommandSource().costPayments()).isEqualTo(request.costPayments());
            assertThat(request.withoutAlternativeCost().alternativeCostId()).isNull();
        }

        @Test
        @DisplayName("Two payments of one cost are refused")
        void duplicatesRefused() {
            assertThatThrownBy(() -> PlayCardRequest.forCard(0).costPayments(List.of(
                    CostPayment.permanent(CostId.CONSPIRE, FIRST), CostPayment.permanent(CostId.CONSPIRE, SECOND))).build())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Naming a cost")
    class NamingACost {

        @Test
        @DisplayName("A payment naming no object still names its cost")
        void emptyPaymentStillNames() {
            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .pay(CostPayment.none(CostId.GRAVEYARD_EXILE)).build();

            assertThat(request.names(CostId.GRAVEYARD_EXILE)).isTrue();
            assertThat(request.payment(CostId.GRAVEYARD_EXILE).isEmpty()).isTrue();
        }

        @Test
        @DisplayName("A cost without a payment isn't named and reads as naming nothing")
        void missingPaymentIsNotNamed() {
            PlayCardRequest request = PlayCardRequest.forCard(0).build();

            assertThat(request.names(CostId.GRAVEYARD_EXILE)).isFalse();
            assertThat(request.payment(CostId.GRAVEYARD_EXILE)).isEqualTo(CostPayment.none(CostId.GRAVEYARD_EXILE));
        }
    }

    @Nested
    @DisplayName("Reading the wire")
    class ReadingTheWire {

        private final ObjectMapper objectMapper = new ObjectMapper();

        @Test
        @DisplayName("Cost payments sent by the client bind to their costs, a slot left out naming nothing")
        void bindsCostPayments() {
            String json = """
                    {"cardIndex":2,"kicked":true,"costPayments":[\
                    {"costId":"SPLICE","permanentIds":["11111111-2222-3333-4444-555555555555"],"handCardIndices":[1]},\
                    {"costId":"DISCARD","handCardIndices":[3]}]}""";

            PlayCardRequest request = objectMapper.readValue(json, PlayCardRequest.class);

            assertThat(request.cardIndex()).isEqualTo(2);
            assertThat(request.kicked()).isTrue();
            assertThat(request.costPayments()).containsExactly(
                    CostPayment.handCard(CostId.DISCARD, 3),
                    CostPayment.of(CostId.SPLICE, List.of(FIRST), List.of(1), List.of()));
        }

        @Test
        @DisplayName("A cost sent with no objects stays named")
        void bindsEmptyPayment() {
            String json = """
                    {"cardIndex":0,"costPayments":[{"costId":"GRAVEYARD_EXILE","graveyardCardIndices":[]}]}""";

            PlayCardRequest request = objectMapper.readValue(json, PlayCardRequest.class);

            assertThat(request.names(CostId.GRAVEYARD_EXILE)).isTrue();
            assertThat(request.payment(CostId.GRAVEYARD_EXILE).isEmpty()).isTrue();
        }

        @Test
        @DisplayName("A request to plot a card binds its plot flag")
        void bindsPlotFlag() {
            PlayCardRequest request = objectMapper.readValue("""
                    {"cardIndex":1,"plot":true}""", PlayCardRequest.class);

            assertThat(request.cardIndex()).isEqualTo(1);
            assertThat(request.plot()).isTrue();
            assertThat(request.costPayments()).isEmpty();
        }

        @Test
        @DisplayName("A payment sent with more objects than its cost takes is refused")
        void refusesPaymentThatDoesNotFit() {
            String json = """
                    {"cardIndex":0,"costPayments":[{"costId":"DISCARD","handCardIndices":[3,4]}]}""";

            assertThatThrownBy(() -> objectMapper.readValue(json, PlayCardRequest.class))
                    .hasRootCauseInstanceOf(IllegalArgumentException.class)
                    .hasRootCauseMessage("The cost DISCARD takes one hand card, not 2");
        }

        @Test
        @DisplayName("A graveyard exile sent with a permanent is refused instead of dropping it")
        void refusesGraveyardExilePermanent() {
            String json = """
                    {"cardIndex":0,"costPayments":[{"costId":"GRAVEYARD_EXILE",\
                    "permanentIds":["11111111-2222-3333-4444-555555555555"],"graveyardCardIndices":[1]}]}""";

            assertThatThrownBy(() -> objectMapper.readValue(json, PlayCardRequest.class))
                    .hasRootCauseMessage("The cost GRAVEYARD_EXILE takes no permanent");
        }

        @Test
        @DisplayName("A payment keyed to a cost binds beside one named by an id, its side -1 when left out")
        void bindsKeyedPayments() {
            String json = """
                    {"cardIndex":0,"costPayments":[\
                    {"costId":{"group":"KICKER","part":0},"permanentIds":["11111111-2222-3333-4444-555555555555"]},\
                    {"costId":{"group":"ADDITIONAL","part":1,"alternative":0},"handCardIndices":[2,3]},\
                    {"costId":"DISCARD","handCardIndices":[4]}]}""";

            PlayCardRequest request = objectMapper.readValue(json, PlayCardRequest.class);

            assertThat(request.costPayments()).containsExactly(
                    CostPayment.handCard(CostId.DISCARD, 4),
                    CostPayment.handCards(CostKey.alternative(CostKey.Group.ADDITIONAL, 1, 0), List.of(2, 3)),
                    CostPayment.permanent(CostKey.of(CostKey.Group.KICKER, 0), FIRST));
        }

        @Test
        @DisplayName("A request's keyed and id payments survive being written and read back")
        void keyedPaymentsRoundTrip() {
            PlayCardRequest request = PlayCardRequest.forCard(1)
                    .pay(CostPayment.permanent(CostKey.of(CostKey.Group.SPLICE, 2), FIRST))
                    .pay(CostPayment.graveyardCards(CostKey.alternative(CostKey.Group.ALTERNATIVE, 0, 1),
                            List.of(0, 5)))
                    .pay(CostPayment.permanent(CostId.SACRIFICE, SECOND))
                    .build();

            String json = objectMapper.writeValueAsString(request);

            assertThat(json).contains("\"costId\":\"SACRIFICE\"")
                    .contains("\"costId\":{\"group\":\"SPLICE\",\"part\":2,\"alternative\":-1}");
            assertThat(objectMapper.readValue(json, PlayCardRequest.class)).isEqualTo(request);
        }

        @Test
        @DisplayName("A payment keyed to an unknown group or with no part is refused")
        void refusesMalformedKey() {
            assertThatThrownBy(() -> objectMapper.readValue("""
                    {"cardIndex":0,"costPayments":[{"costId":{"group":"NOPE","part":0}}]}""", PlayCardRequest.class))
                    .hasRootCauseInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> objectMapper.readValue("""
                    {"cardIndex":0,"costPayments":[{"costId":{"group":"KICKER"}}]}""", PlayCardRequest.class))
                    .hasRootCauseInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A request without cost payments binds to none")
        void bindsWithoutPayments() {
            PlayCardRequest request = objectMapper.readValue("{\"cardIndex\":1}", PlayCardRequest.class);

            assertThat(request.costPayments()).isEmpty();
        }
    }
}
