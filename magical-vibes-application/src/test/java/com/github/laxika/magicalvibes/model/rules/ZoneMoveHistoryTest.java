package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ZoneMoveHistoryTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID opponent = UUID.randomUUID();

    @Nested
    @DisplayName("Arrivals")
    class Arrivals {

        @Test
        @DisplayName("A card put into a graveyard twice this turn counts twice, once per new object")
        void eachArrivalCounts() {
            Card card = card(CardType.CREATURE);
            TurnHistory history = record(
                    move(card, owner, Zone.LIBRARY, Zone.GRAVEYARD, ZoneChangeCause.MILL),
                    move(card, owner, Zone.GRAVEYARD, Zone.HAND, ZoneChangeCause.OTHER),
                    move(card, owner, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD));

            assertThat(ZoneMoveHistory.countArrivals(history, owner, Zone.GRAVEYARD, move -> true)).isEqualTo(2);
            assertThat(ZoneMoveHistory.countArrivals(history, owner, Zone.GRAVEYARD,
                    ZoneMoveHistory.CardMove::fromLibrary)).isEqualTo(1);
            assertThat(ZoneMoveHistory.countArrivals(history, opponent, Zone.GRAVEYARD, move -> true)).isZero();
            assertThat(ZoneMoveHistory.countArrivals(history, null, Zone.GRAVEYARD, move -> true)).isEqualTo(2);
        }

        @Test
        @DisplayName("A token is not a card, but a token that is also a card is")
        void tokensAreNotCards() {
            Card token = card(CardType.CREATURE);
            token.setToken(true);
            Card tokenCard = card(CardType.SORCERY);
            tokenCard.setToken(true);
            tokenCard.setTokenCard(true);
            TurnHistory history = record(
                    departure(token, Zone.GRAVEYARD),
                    move(tokenCard, owner, Zone.STACK, Zone.GRAVEYARD, ZoneChangeCause.RESOLUTION));

            assertThat(ZoneMoveHistory.arrivals(history, owner, Zone.GRAVEYARD))
                    .extracting(ZoneMoveHistory.CardMove::card).containsExactly(tokenCard);
        }

        @Test
        @DisplayName("A permanent that died is a card put into its owner's graveyard from the battlefield")
        void deathIsAGraveyardArrival() {
            Card creature = card(CardType.CREATURE);
            TurnHistory history = record(departure(creature, Zone.GRAVEYARD), departure(card(CardType.LAND),
                    Zone.EXILE));

            assertThat(ZoneMoveHistory.arrivals(history, owner, Zone.GRAVEYARD))
                    .singleElement()
                    .satisfies(move -> {
                        assertThat(move.card()).isSameAs(creature);
                        assertThat(move.from()).isEqualTo(Zone.BATTLEFIELD);
                    });
            assertThat(ZoneMoveHistory.anyArrival(history, null, Zone.EXILE,
                    move -> move.card().hasType(CardType.LAND))).isTrue();
        }

        @Test
        @DisplayName("A permanent card is an artifact, battle, creature, enchantment, land or planeswalker card")
        void permanentCards() {
            TurnHistory history = record(
                    move(card(CardType.ENCHANTMENT), owner, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD),
                    move(card(CardType.INSTANT), owner, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD));

            assertThat(ZoneMoveHistory.countArrivals(history, owner, Zone.GRAVEYARD,
                    ZoneMoveHistory.CardMove::isPermanentCard)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Departures")
    class Departures {

        @Test
        @DisplayName("Each card that left a player's graveyard is a departure from it, whatever its destination")
        void graveyardDepartures() {
            TurnHistory history = record(
                    move(card(CardType.CREATURE), owner, Zone.GRAVEYARD, Zone.EXILE, ZoneChangeCause.OTHER),
                    move(card(CardType.SORCERY), owner, Zone.GRAVEYARD, Zone.STACK, ZoneChangeCause.CAST),
                    move(card(CardType.SORCERY), opponent, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD));

            assertThat(ZoneMoveHistory.departures(history, owner, Zone.GRAVEYARD)).hasSize(2);
            assertThat(ZoneMoveHistory.departures(history, opponent, Zone.GRAVEYARD)).isEmpty();
        }

        @Test
        @DisplayName("A card moved to another player's graveyard left the first player's and arrived in the other's")
        void graveyardToAnotherGraveyard() {
            Card card = card(CardType.CREATURE);
            TurnHistory history = record(move(card, opponent, Zone.GRAVEYARD, Zone.GRAVEYARD, ZoneChangeCause.OTHER)
                    .withFromHolder(owner));

            assertThat(ZoneMoveHistory.departures(history, owner, Zone.GRAVEYARD))
                    .extracting(ZoneMoveHistory.CardMove::card).containsExactly(card);
            assertThat(ZoneMoveHistory.departures(history, opponent, Zone.GRAVEYARD)).isEmpty();
            assertThat(ZoneMoveHistory.arrivals(history, opponent, Zone.GRAVEYARD))
                    .extracting(ZoneMoveHistory.CardMove::card).containsExactly(card);
            assertThat(ZoneMoveHistory.arrivals(history, owner, Zone.GRAVEYARD)).isEmpty();
            assertThat(ZoneMoveHistory.inGraveyardSinceArrival(history, opponent, card.getId(), move -> true))
                    .isTrue();
        }
    }

    @Nested
    @DisplayName("Put there this turn")
    class StayedSinceArrival {

        @Test
        @DisplayName("A card still in the graveyard since it was milled this turn was milled this turn")
        void cardStillThere() {
            Card card = card(CardType.CREATURE);
            TurnHistory history = record(move(card, owner, Zone.LIBRARY, Zone.GRAVEYARD, ZoneChangeCause.MILL));

            assertThat(ZoneMoveHistory.inGraveyardSinceArrival(history, owner, card.getId(),
                    ZoneMoveHistory.CardMove::milled)).isTrue();
            assertThat(ZoneMoveHistory.inGraveyardSinceArrival(history, opponent, card.getId(), move -> true))
                    .isFalse();
            assertThat(ZoneMoveHistory.inGraveyardSinceArrival(history, null, card.getId(), move -> true))
                    .isFalse();
        }

        @Test
        @DisplayName("A card that left and came back by another move is a new object that was not milled")
        void leftAndCameBack() {
            Card card = card(CardType.CREATURE);
            TurnHistory history = record(
                    move(card, owner, Zone.LIBRARY, Zone.GRAVEYARD, ZoneChangeCause.MILL),
                    move(card, owner, Zone.GRAVEYARD, Zone.HAND, ZoneChangeCause.OTHER),
                    move(card, owner, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD));

            assertThat(ZoneMoveHistory.inGraveyardSinceArrival(history, owner, card.getId(),
                    ZoneMoveHistory.CardMove::milled)).isFalse();
            assertThat(ZoneMoveHistory.inGraveyardSinceArrival(history, owner, card.getId(), move -> true))
                    .isTrue();
            assertThat(ZoneMoveHistory.stayedSinceArrival(history, card.getId(), Zone.HAND, move -> true))
                    .isFalse();
        }

        @Test
        @DisplayName("A spell cast from the hand it was put into this turn was cast from among those cards")
        void castFromWhereItArrived() {
            Card drawn = card(CardType.CREATURE);
            Card discardedAndFlashedBack = card(CardType.SORCERY);
            TurnHistory history = record(
                    move(drawn, owner, Zone.LIBRARY, Zone.HAND, ZoneChangeCause.OTHER),
                    move(drawn, owner, Zone.HAND, Zone.STACK, ZoneChangeCause.CAST),
                    move(discardedAndFlashedBack, owner, Zone.LIBRARY, Zone.HAND, ZoneChangeCause.OTHER),
                    move(discardedAndFlashedBack, owner, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD),
                    move(discardedAndFlashedBack, owner, Zone.GRAVEYARD, Zone.STACK, ZoneChangeCause.CAST));

            assertThat(ZoneMoveHistory.castSinceArrival(history, drawn.getId(), Zone.HAND, move -> true)).isTrue();
            assertThat(ZoneMoveHistory.castSinceArrival(history, discardedAndFlashedBack.getId(), Zone.HAND,
                    move -> true)).isFalse();
            assertThat(ZoneMoveHistory.castSinceArrival(history, discardedAndFlashedBack.getId(), Zone.GRAVEYARD,
                    move -> move.from() == Zone.HAND)).isTrue();
        }

        @Test
        @DisplayName("The ids put there this turn are grouped by the graveyard's owner")
        void idsByGraveyard() {
            Card mine = card(CardType.CREATURE);
            Card theirs = card(CardType.CREATURE);
            Card gone = card(CardType.CREATURE);
            TurnHistory history = record(
                    move(mine, owner, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD),
                    move(theirs, opponent, Zone.LIBRARY, Zone.GRAVEYARD, ZoneChangeCause.MILL),
                    move(gone, owner, Zone.HAND, Zone.GRAVEYARD, ZoneChangeCause.DISCARD),
                    move(gone, owner, Zone.GRAVEYARD, Zone.EXILE, ZoneChangeCause.OTHER));

            assertThat(ZoneMoveHistory.cardIdsInGraveyardsSinceArrival(history)).isEqualTo(Map.of(
                    owner, Set.of(mine.getId()), opponent, Set.of(theirs.getId())));
            assertThat(ZoneMoveHistory.cardIdsStayedSinceArrival(history, owner, Zone.GRAVEYARD, move -> true))
                    .containsExactly(mine.getId());
            assertThat(ZoneMoveHistory.cardIdsStayedSinceArrival(history, null, Zone.EXILE, move -> true))
                    .containsExactly(gone.getId());
        }
    }

    private TurnHistory record(ZoneChangeEvent... moves) {
        TurnHistory history = TurnHistory.EMPTY;
        for (ZoneChangeEvent move : moves) {
            history = history.append(move, owner);
        }
        return history;
    }

    private static Card card(CardType type) {
        Card card = new Card();
        card.setType(type);
        return card;
    }

    private static ZoneChangeEvent move(Card card, UUID ownerId, Zone from, Zone to, ZoneChangeCause cause) {
        return new ZoneChangeEvent(card, ownerId, from, to, cause, null, null);
    }

    private ZoneChangeEvent departure(Card card, Zone to) {
        return new ZoneChangeEvent(card, owner, Zone.BATTLEFIELD, to, ZoneChangeCause.DESTROY, new Permanent(card),
                owner);
    }
}
