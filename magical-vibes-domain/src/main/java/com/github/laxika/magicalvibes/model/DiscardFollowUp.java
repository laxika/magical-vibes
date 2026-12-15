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
 * @param targetOpponentsDiscardThenDraw    the queue is the target opponents of a "discard, then draw" spell
 * @param thenEffectSourceCard              the card whose reflexive effect follows the discard
 * @param thenEffect                        pushed as a reflexive triggered ability afterwards ("discard a
 *                                          [matching] card. When you do, [effect]")
 * @param thenEffectCondition               the discarded card must also match it for {@code thenEffect}
 * @param thenEffectTargetId                a pre-bound permanent reference kept for the reflexive effect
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
 * @param castCostReplay                    a cast stopped before paying anything to ask which card its discard cost
 *                                          discards: the choice names that card and nothing is discarded until the
 *                                          cast is made again and pays its costs
 * @param castCostKey                       the cost of {@code castCostReplay}'s cast the chosen card pays: the
 *                                          spell's own discard (a {@link CostKey.Group#ADDITIONAL} key) or a
 *                                          discard of its cast permission (a {@link CostKey.Group#PERMISSION} key)
 */
public record DiscardFollowUp(int rummageDrawCount,
                              List<UUID> remainingEachPlayerDiscards, UUID eachPlayerControllerId,
                              int eachPlayerAmount,
                              boolean targetOpponentsDiscardThenDraw,
                              Card thenEffectSourceCard, CardEffect thenEffect, CardPredicate thenEffectCondition,
                              UUID thenEffectTargetId,
                              UUID thenEffectSourcePermanentId, Permanent thenEffectSourcePermanentSnapshot,
                              int thenEffectEventValue, UUID thenEffectTriggeringPlayerId,
                              boolean resolveThenDuringSameResolution,
                              boolean collectsDiscardedCards, List<UUID> discardedCardIds,
                              Permanent enteringPermanent, UUID enteringControllerId,
                              StackEntry pendingSpellCast, GameData.SpellCastReplay castCostReplay,
                              CostKey castCostKey) {

    public static final DiscardFollowUp NONE = new Builder().build();

    public DiscardFollowUp {
        remainingEachPlayerDiscards = List.copyOf(remainingEachPlayerDiscards);
        discardedCardIds = List.copyOf(discardedCardIds);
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

    /**
     * Names the card {@code replay}'s cast discards for its discard cost {@code key}, a cast stopped before paying
     * anything to ask for it; the choice discards nothing itself.
     */
    public static DiscardFollowUp castCostChoice(GameData.SpellCastReplay replay, CostKey key) {
        Builder b = new Builder();
        b.castCostReplay = replay;
        b.castCostKey = key;
        return b.build();
    }

    /** Selects whether the discard rider continues the current spell resolution. */
    public DiscardFollowUp withSameResolutionContinuation(boolean enabled) {
        Builder b = toBuilder();
        b.resolveThenDuringSameResolution = enabled;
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

    /** The same follow-up with the each-player remainder advanced past the current chooser. */
    public DiscardFollowUp withRemainingEachPlayer(List<UUID> remaining) {
        Builder b = toBuilder();
        b.remainingEachPlayerDiscards = remaining;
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
        b.targetOpponentsDiscardThenDraw = targetOpponentsDiscardThenDraw;
        b.thenEffectSourceCard = thenEffectSourceCard;
        b.thenEffect = thenEffect;
        b.thenEffectCondition = thenEffectCondition;
        b.thenEffectTargetId = thenEffectTargetId;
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
        b.castCostReplay = castCostReplay;
        b.castCostKey = castCostKey;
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
        private boolean targetOpponentsDiscardThenDraw;
        private Card thenEffectSourceCard;
        private CardEffect thenEffect;
        private CardPredicate thenEffectCondition;
        private UUID thenEffectTargetId;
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
        private GameData.SpellCastReplay castCostReplay;
        private CostKey castCostKey;

        private DiscardFollowUp build() {
            return new DiscardFollowUp(rummageDrawCount,
                    remainingEachPlayerDiscards, eachPlayerControllerId,
                    eachPlayerAmount,
                    targetOpponentsDiscardThenDraw,
                    thenEffectSourceCard, thenEffect, thenEffectCondition,
                    thenEffectTargetId,
                    thenEffectSourcePermanentId, thenEffectSourcePermanentSnapshot,
                    thenEffectEventValue, thenEffectTriggeringPlayerId,
                    resolveThenDuringSameResolution,
                    collectsDiscardedCards, discardedCardIds,
                    enteringPermanent, enteringControllerId,
                    pendingSpellCast, castCostReplay, castCostKey);
        }
    }
}
