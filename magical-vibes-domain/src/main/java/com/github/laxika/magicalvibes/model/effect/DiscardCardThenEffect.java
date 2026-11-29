package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * "Discard a [card matching filter]. If you do, [thenEffect]."
 *
 * <p>At resolution the controller discards a card from their hand that matches {@code filter}.
 * If (and only if) a card is actually discarded, {@code thenEffect} is pushed onto the stack as a
 * reflexive triggered ability. If the hand has no matching card, nothing happens. Wrap in
 * {@link MayEffect} for the optional "you may discard" case (Pack Guardian).
 *
 * @param filter           predicate to match discardable hand cards
 * @param thenEffect       effect to execute after a successful discard
 * @param cardDescription  human-readable description of what is discarded (e.g. "a land card")
 * @param condition        optional predicate tested against the discarded card before executing
 *                         {@code thenEffect}
 * @param useEntryTarget   when true, the entry's pre-bound target is carried through the discard
 *                         choice to the reflexive effect instead of asking for a new target
 * @param player            who must discard ({@code you()} by default); never a declared target: the
 *                          player is read from the entry ({@code triggeringPlayer()},
 *                          {@code targetPlayerDeclaredElsewhere()}, ...)
 * @param resolveThenDuringSameResolution continue resolving the current spell or ability after the discard
 *                          instead of creating a trigger
 * @param thenWithoutDiscard when true, {@code thenEffect} still resolves when there is no card to
 *                          discard ("Discard a card, then draw a card" is not an "if you do" clause)
 * @param discardedManaValueIsX the reflexive ability's X is the discarded card's mana value, for its target as for
 *                          its effect ("destroy target nonland permanent an opponent controls with mana value less
 *                          than or equal to the mana value of the discarded card", Argentum Masticore)
 */
public record DiscardCardThenEffect(
        CardPredicate filter,
        CardEffect thenEffect,
        String cardDescription,
        CardPredicate condition,
        boolean useEntryTarget,
        PlayerSubject player,
        boolean resolveThenDuringSameResolution,
        boolean thenWithoutDiscard,
        boolean discardedManaValueIsX
) implements CardEffect {

    public DiscardCardThenEffect {
        Objects.requireNonNull(player, "player");
        if (player.declaresTarget()) {
            throw new IllegalArgumentException("A discard-then effect declares no player target: " + player);
        }
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 CardPredicate condition, boolean useEntryTarget,
                                 PlayerSubject player, boolean resolveThenDuringSameResolution,
                                 boolean thenWithoutDiscard) {
        this(filter, thenEffect, cardDescription, condition, useEntryTarget, player,
                resolveThenDuringSameResolution, thenWithoutDiscard, false);
    }

    /**
     * "Discard a card. When you discard a card this way, [thenEffect]" whose reflexive ability reads the discarded
     * card's mana value as X.
     */
    public static DiscardCardThenEffect withDiscardedManaValueAsX(CardEffect thenEffect) {
        return new DiscardCardThenEffect(null, thenEffect, "a card", null, false, Subjects.you(),
                false, false, true);
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 CardPredicate condition, boolean useEntryTarget,
                                 PlayerSubject player, boolean resolveThenDuringSameResolution) {
        this(filter, thenEffect, cardDescription, condition, useEntryTarget, player,
                resolveThenDuringSameResolution, false);
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 CardPredicate condition, boolean useEntryTarget,
                                 PlayerSubject player) {
        this(filter, thenEffect, cardDescription, condition, useEntryTarget, player, false);
    }

    /** Continues resolving the current spell after the discard instead of creating a trigger. */
    public static DiscardCardThenEffect continuing(CardPredicate filter, CardEffect thenEffect,
                                                   String cardDescription) {
        return new DiscardCardThenEffect(filter, thenEffect, cardDescription, null, false,
                Subjects.you(), true);
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription) {
        this(filter, thenEffect, cardDescription, null, false, Subjects.you());
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 CardPredicate condition) {
        this(filter, thenEffect, cardDescription, condition, false, Subjects.you());
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 boolean useEntryTarget) {
        this(filter, thenEffect, cardDescription, null, useEntryTarget, Subjects.you());
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 CardPredicate condition, boolean useEntryTarget) {
        this(filter, thenEffect, cardDescription, condition, useEntryTarget, Subjects.you());
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 PlayerSubject player) {
        this(filter, thenEffect, cardDescription, null, false, player);
    }

    public DiscardCardThenEffect(CardPredicate filter, CardEffect thenEffect, String cardDescription,
                                 PlayerSubject player, boolean useEntryTarget) {
        this(filter, thenEffect, cardDescription, null, useEntryTarget, player);
    }

    @Override
    public TargetSpec targetSpec() {
        return useEntryTarget && thenEffect != null ? thenEffect.targetSpec() : TargetSpec.NONE;
    }
}
