package com.github.laxika.magicalvibes.networking.message;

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
    private static final CostKey CASUALTY = CostKey.of(CostKey.Group.CASUALTY, 0);
    private static final CostKey CONSPIRE = CostKey.of(CostKey.Group.CONSPIRE, 0);
    private static final CostKey SPLICE = CostKey.of(CostKey.Group.SPLICE, 0);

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
                    .pay(CostPayment.permanent(CostKey.additional(0), FIRST))
                    .pay(CostPayment.handCard(CostKey.additional(0), 2))
                    .pay(null)
                    .build();

            assertThat(request.costPayments())
                    .containsExactly(CostPayment.of(CostKey.additional(0), List.of(FIRST), List.of(2), List.of()));
        }

        @Test
        @DisplayName("A payment named afterwards replaces the one of the same cost")
        void withPaymentReplaces() {
            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .pay(CostPayment.permanent(SPLICE, FIRST))
                    .pay(CostPayment.handCard(CostKey.additional(0), 1))
                    .build()
                    .withPayment(CostPayment.permanent(SPLICE, SECOND));

            assertThat(request.payment(SPLICE).permanentIds()).containsExactly(SECOND);
            assertThat(request.payment(CostKey.additional(0)).handCardIndex()).isEqualTo(1);
            assertThat(request.withPayment(null)).isEqualTo(request);
        }

        @Test
        @DisplayName("Setting the payment list replaces every payment")
        void costPaymentsReplaces() {
            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .pay(CostPayment.permanent(SPLICE, FIRST))
                    .costPayments(List.of(CostPayment.handCard(CostKey.additional(0), 1)))
                    .build();

            assertThat(request.costPayments()).containsExactly(CostPayment.handCard(CostKey.additional(0), 1));
            assertThat(PlayCardRequest.forCard(0).costPayments(null).build().costPayments()).isEmpty();
        }

        @Test
        @DisplayName("A copy keeps every component, the payments too")
        void toBuilderKeepsEverything() {
            PlayCardRequest request = PlayCardRequest.forCard(4).xValue(2).targetId(FIRST).kicked(true)
                    .alternativeCostId("evoke").commandCardId(SECOND).plot(true)
                    .pay(CostPayment.permanent(CostKey.additional(0), FIRST)).build();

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
                    CostPayment.permanent(CONSPIRE, FIRST), CostPayment.permanent(CONSPIRE, SECOND))).build())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Naming a cost")
    class NamingACost {

        @Test
        @DisplayName("Announcing a cost names it with a payment naming no object")
        void announcingNamesTheCost() {
            CostKey lifeSide = CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1);

            PlayCardRequest request = PlayCardRequest.forCard(0).announce(lifeSide).build();

            assertThat(request.costPayments()).containsExactly(CostPayment.none(lifeSide));
        }

        @Test
        @DisplayName("Paying with a payment naming no object names nothing")
        void emptyPaymentNamesNothing() {
            PlayCardRequest request = PlayCardRequest.forCard(0)
                    .pay(CostPayment.none(CostKey.additional(0))).build();

            assertThat(request.costPayments()).isEmpty();
        }

        @Test
        @DisplayName("A cost without a payment reads as naming nothing")
        void missingPaymentNamesNothing() {
            PlayCardRequest request = PlayCardRequest.forCard(0).build();

            assertThat(request.payment(CASUALTY)).isEqualTo(CostPayment.none(CASUALTY));
        }
    }

    @Nested
    @DisplayName("Reading the wire")
    class ReadingTheWire {

        private final ObjectMapper objectMapper = new ObjectMapper();

        @Test
        @DisplayName("Cost payments sent by the client bind to their keys, a slot left out naming nothing")
        void bindsCostPayments() {
            String json = """
                    {"cardIndex":2,"kicked":true,"costPayments":[\
                    {"key":{"group":"SPLICE","part":0},"permanentIds":["11111111-2222-3333-4444-555555555555"],\
                    "handCardIndices":[1]},\
                    {"key":{"group":"CASUALTY","part":0},"permanentIds":["11111111-2222-3333-4444-555555555555"]}]}""";

            PlayCardRequest request = objectMapper.readValue(json, PlayCardRequest.class);

            assertThat(request.cardIndex()).isEqualTo(2);
            assertThat(request.kicked()).isTrue();
            assertThat(request.costPayments()).containsExactly(
                    CostPayment.permanent(CASUALTY, FIRST),
                    CostPayment.of(SPLICE, List.of(FIRST), List.of(1), List.of()));
        }

        @Test
        @DisplayName("A cost sent with no objects stays named")
        void bindsEmptyPayment() {
            String json = """
                    {"cardIndex":0,"costPayments":[{"key":{"group":"CONSPIRE","part":0},"permanentIds":[]}]}""";

            PlayCardRequest request = objectMapper.readValue(json, PlayCardRequest.class);

            assertThat(request.costPayments()).containsExactly(CostPayment.none(CONSPIRE));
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
        @DisplayName("A payment binds whatever objects it names, its cost checking them when the cast is")
        void bindsObjectsUnchecked() {
            String json = """
                    {"cardIndex":0,"costPayments":[{"key":{"group":"CONSPIRE","part":0},\
                    "permanentIds":["11111111-2222-3333-4444-555555555555"],"handCardIndices":[3,4]}]}""";

            PlayCardRequest request = objectMapper.readValue(json, PlayCardRequest.class);

            assertThat(request.costPayments())
                    .containsExactly(CostPayment.of(CONSPIRE, List.of(FIRST), List.of(3, 4), List.of()));
        }

        @Test
        @DisplayName("Payments keyed to costs of several groups bind, a side -1 when left out")
        void bindsKeyedPayments() {
            String json = """
                    {"cardIndex":0,"costPayments":[\
                    {"key":{"group":"KICKER","part":0},"permanentIds":["11111111-2222-3333-4444-555555555555"]},\
                    {"key":{"group":"ADDITIONAL","part":1,"alternative":0},"handCardIndices":[2,3]},\
                    {"key":{"group":"CASUALTY","part":0},"permanentIds":["11111111-2222-3333-4444-555555555555"]}]}""";

            PlayCardRequest request = objectMapper.readValue(json, PlayCardRequest.class);

            assertThat(request.costPayments()).containsExactly(
                    CostPayment.handCards(CostKey.alternative(CostKey.Group.ADDITIONAL, 1, 0), List.of(2, 3)),
                    CostPayment.permanent(CostKey.of(CostKey.Group.KICKER, 0), FIRST),
                    CostPayment.permanent(CASUALTY, FIRST));
        }

        @Test
        @DisplayName("A request's payments survive being written and read back, each under its key")
        void keyedPaymentsRoundTrip() {
            PlayCardRequest request = PlayCardRequest.forCard(1)
                    .pay(CostPayment.permanent(CostKey.of(CostKey.Group.SPLICE, 2), FIRST))
                    .pay(CostPayment.graveyardCards(CostKey.alternative(CostKey.Group.ALTERNATIVE, 0, 1),
                            List.of(0, 5)))
                    .pay(CostPayment.permanent(CASUALTY, SECOND))
                    .build();

            String json = objectMapper.writeValueAsString(request);

            assertThat(json).contains("\"key\":{\"group\":\"CASUALTY\",\"part\":0,\"alternative\":-1}")
                    .contains("\"key\":{\"group\":\"SPLICE\",\"part\":2,\"alternative\":-1}")
                    .doesNotContain("costId");
            assertThat(objectMapper.readValue(json, PlayCardRequest.class)).isEqualTo(request);
        }

        @Test
        @DisplayName("A payment keyed to an unknown group, with no part or by a name rather than a key is refused")
        void refusesMalformedKey() {
            assertThatThrownBy(() -> objectMapper.readValue("""
                    {"cardIndex":0,"costPayments":[{"key":{"group":"NOPE","part":0}}]}""", PlayCardRequest.class))
                    .hasRootCauseInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> objectMapper.readValue("""
                    {"cardIndex":0,"costPayments":[{"key":{"group":"KICKER"}}]}""", PlayCardRequest.class))
                    .hasRootCauseInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> objectMapper.readValue("""
                    {"cardIndex":0,"costPayments":[{"key":"CASUALTY"}]}""", PlayCardRequest.class))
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
