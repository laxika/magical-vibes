package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * The objects chosen to pay one cost, named by identity: the permanents, the hand cards, the graveyard cards, the
 * exiled cards and the spells on the stack (named by their cards). A caller that was given indices (a cast's {@code CostPayment}, a prompt's answer) turns them into the
 * cards before it asks a {@link CostHandler}, so a cost paid earlier that moved cards can't shift what a later one pays.
 * A counter cost's objects also say which kind of counter its payer chose to remove ({@code counterKinds}): one kind
 * for each permanent named (a permanent named twice gives two counters), or every counter's kind when one permanent
 * pays them all; a {@code null} kind, or no kinds at all, leaves the kind to the cost. A {@code null} list is empty; the
 * lists are unmodifiable copies.
 */
public record CostObjects(List<UUID> permanentIds, List<Card> handCards, List<Card> graveyardCards,
                          List<Card> exiledCards, List<CounterType> counterKinds, List<Card> stackCards) {

    public static final CostObjects NONE = new CostObjects(List.of(), List.of(), List.of(), List.of());

    public CostObjects {
        permanentIds = permanentIds == null ? List.of() : List.copyOf(permanentIds);
        handCards = handCards == null ? List.of() : List.copyOf(handCards);
        graveyardCards = graveyardCards == null ? List.of() : List.copyOf(graveyardCards);
        exiledCards = exiledCards == null ? List.of() : List.copyOf(exiledCards);
        counterKinds = counterKinds == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(counterKinds));
        stackCards = stackCards == null ? List.of() : List.copyOf(stackCards);
    }

    /** The permanents, hand cards, graveyard cards and exiled cards named with counter kinds, no spell. */
    public CostObjects(List<UUID> permanentIds, List<Card> handCards, List<Card> graveyardCards,
                       List<Card> exiledCards, List<CounterType> counterKinds) {
        this(permanentIds, handCards, graveyardCards, exiledCards, counterKinds, List.of());
    }

    /** The permanents, hand cards, graveyard cards and exiled cards named, no counter kind. */
    public CostObjects(List<UUID> permanentIds, List<Card> handCards, List<Card> graveyardCards,
                       List<Card> exiledCards) {
        this(permanentIds, handCards, graveyardCards, exiledCards, List.of());
    }

    /** The permanents, hand cards and graveyard cards named, no exiled card. */
    public CostObjects(List<UUID> permanentIds, List<Card> handCards, List<Card> graveyardCards) {
        this(permanentIds, handCards, graveyardCards, List.of());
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

    /**
     * The permanents {@code permanentIds} a counter cost removes counters from, with the kinds {@code counterKinds}
     * its payer chose ({@code null}: none chosen).
     */
    public static CostObjects counters(List<UUID> permanentIds, List<CounterType> counterKinds) {
        return new CostObjects(permanentIds, List.of(), List.of(), List.of(), counterKinds);
    }

    /** The exiled cards {@code cards}. */
    public static CostObjects exiledCards(List<Card> cards) {
        return new CostObjects(List.of(), List.of(), List.of(), cards);
    }

    /** The spells on the stack {@code cards} names, each by its card. */
    public static CostObjects stackCards(List<Card> cards) {
        return new CostObjects(List.of(), List.of(), List.of(), List.of(), List.of(), cards);
    }

    /** How many objects are named, spells on the stack aside. */
    public int size() {
        return permanentIds.size() + handCards.size() + graveyardCards.size() + exiledCards.size();
    }

    /** Whether no object is named. */
    public boolean isEmpty() {
        return permanentIds.isEmpty() && handCards.isEmpty() && graveyardCards.isEmpty() && exiledCards.isEmpty()
                && stackCards.isEmpty();
    }
}
