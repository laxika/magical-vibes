package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;

import java.util.List;
import java.util.UUID;

/**
 * The objects chosen to pay one cost, named by identity: the permanents, the hand cards and the graveyard cards. A
 * caller that was given indices (a cast's {@code CostPayment}, a prompt's answer) turns them into the cards before it
 * asks a {@link CostHandler}, so a cost paid earlier that moved cards can't shift what a later one pays. A {@code null}
 * list is empty; the lists are unmodifiable copies.
 */
public record CostObjects(List<UUID> permanentIds, List<Card> handCards, List<Card> graveyardCards) {

    public static final CostObjects NONE = new CostObjects(List.of(), List.of(), List.of());

    public CostObjects {
        permanentIds = permanentIds == null ? List.of() : List.copyOf(permanentIds);
        handCards = handCards == null ? List.of() : List.copyOf(handCards);
        graveyardCards = graveyardCards == null ? List.of() : List.copyOf(graveyardCards);
    }

    /** The permanents {@code permanentIds}. */
    public static CostObjects permanents(List<UUID> permanentIds) {
        return new CostObjects(permanentIds, List.of(), List.of());
    }

    /** The hand cards {@code cards}. */
    public static CostObjects handCards(List<Card> cards) {
        return new CostObjects(List.of(), cards, List.of());
    }

    /** The graveyard cards {@code cards}. */
    public static CostObjects graveyardCards(List<Card> cards) {
        return new CostObjects(List.of(), List.of(), cards);
    }

    /** Whether no object is named. */
    public boolean isEmpty() {
        return permanentIds.isEmpty() && handCards.isEmpty() && graveyardCards.isEmpty();
    }
}
