package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Carry-over work attached to a {@link PendingInteraction.DiscardChoice} and performed (or
 * continued) when the discard sequence completes. Rides the fresh-record-per-pick re-begins,
 * replacing the per-mechanic {@code pending*} fields {@code GameData} used to hold. Build one with
 * the static factories and the {@code with*} copies; the canonical constructor is for them only.
 *
 * @param rummageDrawCount                  draws that many cards afterwards ("discard, then draw")
 * @param remainingEachPlayerDiscards       the APNAP remainder of an "each player discards" flow, advanced by
 *                                          {@code PlayerInteractionSupport.startNextEachPlayerDiscard} after each
 *                                          player finishes
 * @param eachPlayerControllerId            the controller of that flow; non-null marks the follow-up as part of it
 * @param eachPlayerAmount                  how many cards each chooser of that flow discards
 * @param eachPlayerAmounts                 when non-empty, overrides {@code eachPlayerAmount} with a per-chooser
 *                                          amount parallel to {@code remainingEachPlayerDiscards} ("each player
 *                                          discards a third of their hand", Pox)
 * @param targetOpponentsDiscardThenDraw    the queue is the target opponents of a "discard, then draw" spell
 * @param thenEffectSourceCard              the card whose reflexive effect follows the discard
 * @param thenEffect                        pushed as a reflexive triggered ability afterwards ("discard a
 *                                          [matching] card. When you do, [effect]")
 * @param thenEffectCondition               the discarded card must also match it for {@code thenEffect}
 * @param thenEffectTargetId                a pre-bound permanent reference kept for the reflexive effect
 * @param thenEffectUsesDiscardedManaValue  the discarded card's mana value is X while choosing and resolving a
 *                                          targeted reflexive effect
 * @param thenEffectSourcePermanentId       the source permanent of the entry that asked for the discard
 * @param thenEffectSourcePermanentSnapshot that source as it last existed
 * @param thenEffectEventValue              the asking entry's event value, kept for the reflexive effect
 * @param thenEffectTriggeringPlayerId      the player the reflexive effect's trigger event was about ("that player
 *                                          controls"), which its target choice and stack entry carry as their
 *                                          triggering player
 * @param resolveThenDuringSameResolution   continue the current resolution after the discard instead of
 *                                          creating a trigger
 * @param collectsDiscardedCards            whether {@link #withDiscardedCard(UUID)} records each discarded card
 * @param discardedCardIds                  the cards discarded so far, when {@code collectsDiscardedCards}
 * @param enteringPermanent                 a permanent whose entry completes after its controller discards
 * @param enteringControllerId              that permanent's controller
 * @param pendingSpellCast                  a queued exile cast completed after its mandatory discard payment
 */
public record DiscardFollowUp(int rummageDrawCount,
                              List<UUID> remainingEachPlayerDiscards, UUID eachPlayerControllerId,
                              int eachPlayerAmount, List<Integer> eachPlayerAmounts,
                              boolean targetOpponentsDiscardThenDraw,
                              Card thenEffectSourceCard, CardEffect thenEffect, CardPredicate thenEffectCondition,
                              UUID thenEffectTargetId, boolean thenEffectUsesDiscardedManaValue,
                              UUID thenEffectSourcePermanentId, Permanent thenEffectSourcePermanentSnapshot,
                              int thenEffectEventValue, UUID thenEffectTriggeringPlayerId,
                              boolean resolveThenDuringSameResolution,
                              boolean collectsDiscardedCards, List<UUID> discardedCardIds,
                              Permanent enteringPermanent, UUID enteringControllerId,
                              StackEntry pendingSpellCast) {

    public static final DiscardFollowUp NONE = new Builder().build();

    public DiscardFollowUp {
        remainingEachPlayerDiscards = List.copyOf(remainingEachPlayerDiscards);
        eachPlayerAmounts = List.copyOf(eachPlayerAmounts);
        discardedCardIds = List.copyOf(discardedCardIds);
    }

    public static DiscardFollowUp rummage(int drawCount) {
        Builder b = new Builder();
        b.rummageDrawCount = drawCount;
        return b.build();
    }

    public static DiscardFollowUp eachPlayer(List<UUID> remainingChoosers, UUID controllerId, int amount) {
        Builder b = new Builder();
        b.remainingEachPlayerDiscards = remainingChoosers;
        b.eachPlayerControllerId = controllerId;
        b.eachPlayerAmount = amount;
        return b.build();
    }

    public static DiscardFollowUp targetOpponentsDiscardThenDraw(List<UUID> remainingChoosers) {
        Builder b = new Builder();
        b.remainingEachPlayerDiscards = remainingChoosers;
        b.targetOpponentsDiscardThenDraw = true;
        return b.build();
    }

    /**
     * Each-player discard where each chooser discards their own amount ({@code amounts} parallel to
     * {@code remainingChoosers}). Used when the count is computed per player (Pox: a third of each
     * player's own hand, rounded up).
     */
    public static DiscardFollowUp eachPlayerVariableAmounts(List<UUID> remainingChoosers, UUID controllerId,
            List<Integer> amounts) {
        Builder b = new Builder();
        b.remainingEachPlayerDiscards = remainingChoosers;
        b.eachPlayerControllerId = controllerId;
        b.eachPlayerAmounts = amounts;
        return b.build();
    }

    /**
     * Push {@code thenEffect} onto the stack as a reflexive triggered ability once the discard
     * completes ("discard a [matching] card. When you do, [effect]").
     */
    public static DiscardFollowUp thenEffect(Card sourceCard, CardEffect thenEffect) {
        return thenEffect(sourceCard, thenEffect, null, null);
    }

    /**
     * Pushes {@code thenEffect} after the discard, only when the discarded card also matches {@code condition}
     * (when non-null), preserving a pre-bound non-targeting permanent reference through the interactive
     * discard choice.
     */
    public static DiscardFollowUp thenEffect(Card sourceCard, CardEffect thenEffect,
                                              CardPredicate condition, UUID thenEffectTargetId) {
        Builder b = new Builder();
        b.thenEffectSourceCard = sourceCard;
        b.thenEffect = thenEffect;
        b.thenEffectCondition = condition;
        b.thenEffectTargetId = thenEffectTargetId;
        return b.build();
    }

    /** Pushes a reflexive effect and retains every card discarded in the event for that effect. */
    public static DiscardFollowUp thenEffectWithEventValueAndDiscardedCards(
            Card sourceCard, CardEffect thenEffect, int eventValue, UUID sourcePermanentId,
            Permanent sourcePermanentSnapshot) {
        Builder b = new Builder();
        b.thenEffectSourceCard = sourceCard;
        b.thenEffect = thenEffect;
        b.thenEffectSourcePermanentId = sourcePermanentId;
        b.thenEffectSourcePermanentSnapshot = sourcePermanentSnapshot;
        b.thenEffectEventValue = eventValue;
        b.collectsDiscardedCards = true;
        return b.build();
    }

    /** Completes a permanent's entry after the controller discards the required card. */
    public static DiscardFollowUp enteringPermanent(Permanent permanent, UUID controllerId) {
        Builder b = new Builder();
        b.enteringPermanent = permanent;
        b.enteringControllerId = controllerId;
        return b.build();
    }

    /**
     * Whether this follow-up belongs to an "each player discards" queue. Such choices are collected
     * in APNAP order and discarded together once the queue drains (CR 101.4).
     */
    public boolean eachPlayerQueue() {
        return eachPlayerControllerId != null;
    }

    /** Completes an exile cast after its mandatory discard cost is paid. */
    public DiscardFollowUp withPendingSpellCast(StackEntry pendingCast) {
        Builder b = toBuilder();
        b.pendingSpellCast = pendingCast;
        return b.build();
    }

    /** Selects whether the discard rider continues the current spell resolution. */
    public DiscardFollowUp withSameResolutionContinuation(boolean enabled) {
        Builder b = toBuilder();
        b.resolveThenDuringSameResolution = enabled;
        return b.build();
    }

    /** The reflexive ability's X is the discarded card's mana value, for its target as for its effect. */
    public DiscardFollowUp withDiscardedManaValueAsX() {
        Builder b = toBuilder();
        b.thenEffectUsesDiscardedManaValue = true;
        return b.build();
    }

    /**
     * The same follow-up for a reflexive ability whose trigger event was about {@code playerId} ("destroy target
     * creature that player controls", Dokuchi Silencer): the reflexive target is chosen with that player as the
     * filter context's triggering player, and the reflexive stack entry keeps it for the resolution recheck.
     */
    public DiscardFollowUp withTriggeringPlayer(UUID playerId) {
        Builder b = toBuilder();
        b.thenEffectTriggeringPlayerId = playerId;
        return b.build();
    }

    public DiscardFollowUp withSourceContext(UUID sourcePermanentId,
                                             Permanent sourcePermanentSnapshot,
                                             int eventValue) {
        Builder b = toBuilder();
        b.thenEffectSourcePermanentId = sourcePermanentId;
        b.thenEffectSourcePermanentSnapshot = sourcePermanentSnapshot;
        b.thenEffectEventValue = eventValue;
        return b.build();
    }

    /**
     * The same follow-up with the each-player remainder (both choosers and their per-player amounts)
     * advanced past the current chooser.
     */
    public DiscardFollowUp withRemainingEachPlayer(List<UUID> remaining, List<Integer> remainingAmounts) {
        Builder b = toBuilder();
        b.remainingEachPlayerDiscards = remaining;
        b.eachPlayerAmounts = remainingAmounts;
        return b.build();
    }

    /** Copies unresolved entry and spell payloads for an independent simulated choice. */
    public DiscardFollowUp deepCopyEntryPayloads() {
        Builder b = toBuilder();
        b.enteringPermanent = enteringPermanent == null ? null : new Permanent(enteringPermanent);
        b.pendingSpellCast = pendingSpellCast == null ? null : new StackEntry(pendingSpellCast);
        return b.build();
    }

    public DiscardFollowUp withDiscardedCard(UUID cardId) {
        if (!collectsDiscardedCards) return this;
        Builder b = toBuilder();
        List<UUID> updatedCardIds = new ArrayList<>(discardedCardIds);
        updatedCardIds.add(cardId);
        b.discardedCardIds = updatedCardIds;
        return b.build();
    }

    private Builder toBuilder() {
        Builder b = new Builder();
        b.rummageDrawCount = rummageDrawCount;
        b.remainingEachPlayerDiscards = remainingEachPlayerDiscards;
        b.eachPlayerControllerId = eachPlayerControllerId;
        b.eachPlayerAmount = eachPlayerAmount;
        b.eachPlayerAmounts = eachPlayerAmounts;
        b.targetOpponentsDiscardThenDraw = targetOpponentsDiscardThenDraw;
        b.thenEffectSourceCard = thenEffectSourceCard;
        b.thenEffect = thenEffect;
        b.thenEffectCondition = thenEffectCondition;
        b.thenEffectTargetId = thenEffectTargetId;
        b.thenEffectUsesDiscardedManaValue = thenEffectUsesDiscardedManaValue;
        b.thenEffectSourcePermanentId = thenEffectSourcePermanentId;
        b.thenEffectSourcePermanentSnapshot = thenEffectSourcePermanentSnapshot;
        b.thenEffectEventValue = thenEffectEventValue;
        b.thenEffectTriggeringPlayerId = thenEffectTriggeringPlayerId;
        b.resolveThenDuringSameResolution = resolveThenDuringSameResolution;
        b.collectsDiscardedCards = collectsDiscardedCards;
        b.discardedCardIds = discardedCardIds;
        b.enteringPermanent = enteringPermanent;
        b.enteringControllerId = enteringControllerId;
        b.pendingSpellCast = pendingSpellCast;
        return b;
    }

    /**
     * Mutable staging for the factories and {@code with*} copies, so no caller lists the components positionally:
     * each sets only the components it changes and {@link #build()} is the one canonical-constructor call.
     */
    private static final class Builder {
        private int rummageDrawCount;
        private List<UUID> remainingEachPlayerDiscards = List.of();
        private UUID eachPlayerControllerId;
        private int eachPlayerAmount;
        private List<Integer> eachPlayerAmounts = List.of();
        private boolean targetOpponentsDiscardThenDraw;
        private Card thenEffectSourceCard;
        private CardEffect thenEffect;
        private CardPredicate thenEffectCondition;
        private UUID thenEffectTargetId;
        private boolean thenEffectUsesDiscardedManaValue;
        private UUID thenEffectSourcePermanentId;
        private Permanent thenEffectSourcePermanentSnapshot;
        private int thenEffectEventValue;
        private UUID thenEffectTriggeringPlayerId;
        private boolean resolveThenDuringSameResolution;
        private boolean collectsDiscardedCards;
        private List<UUID> discardedCardIds = List.of();
        private Permanent enteringPermanent;
        private UUID enteringControllerId;
        private StackEntry pendingSpellCast;

        private DiscardFollowUp build() {
            return new DiscardFollowUp(rummageDrawCount,
                    remainingEachPlayerDiscards, eachPlayerControllerId,
                    eachPlayerAmount, eachPlayerAmounts,
                    targetOpponentsDiscardThenDraw,
                    thenEffectSourceCard, thenEffect, thenEffectCondition,
                    thenEffectTargetId, thenEffectUsesDiscardedManaValue,
                    thenEffectSourcePermanentId, thenEffectSourcePermanentSnapshot,
                    thenEffectEventValue, thenEffectTriggeringPlayerId,
                    resolveThenDuringSameResolution,
                    collectsDiscardedCards, discardedCardIds,
                    enteringPermanent, enteringControllerId,
                    pendingSpellCast);
        }
    }
}
