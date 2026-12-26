package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.AsEntersDiscardEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Carry-over work attached to a {@link PendingInteraction.DiscardChoice} and performed (or
 * continued) when the discard sequence completes. Rides the fresh-record-per-pick re-begins,
 * replacing the per-mechanic {@code pending*} fields {@code GameData} used to hold. Build one with
 * the static factories and the {@code with*} copies; the canonical constructor is for them only.
 *
 * @param remainingEachPlayerDiscards       the APNAP remainder of an "each player discards" flow, advanced by
 *                                          {@code PlayerInteractionSupport.startNextEachPlayerDiscard} after each
 *                                          player finishes
 * @param eachPlayerControllerId            the controller of that flow; non-null marks the follow-up as part of it
 * @param eachPlayerAmount                  how many cards each chooser of that flow discards
 * @param targetOpponentsDiscardThenDraw    the queue is the target opponents of a "discard, then draw" spell
 * @param sourceCard                       the card whose ability asked for the discard {@code thenEffect} follows
 * @param thenEffect                       what the ability that asked for the discard goes on with
 * @param asEntersEntry                    the entry whose permanent has these cards discarded "as it enters"
 * @param discardedCardIds                 the cards discarded so far for {@code asEntersEntry}
 * @param entryRequest                      the entry of a permanent that waits for its controller to discard
 * @param castCostReplay                    a cast stopped before paying anything to ask which card its discard cost
 *                                          discards: the choice names that card and nothing is discarded until the
 *                                          cast is made again and pays its costs
 * @param castCostKey                       the cost of {@code castCostReplay}'s cast the chosen card pays: the
 *                                          spell's own discard (a {@link CostKey.Group#ADDITIONAL} key) or a
 *                                          discard of its cast permission (a {@link CostKey.Group#PERMISSION} key)
 * @param ransomPicks                       the cards named so far to pay an "unless" ransom paid together with the
 *                                          other players' ({@code UnlessPaysEffect.payingTogether()}), discarded only
 *                                          once every player answered; {@code null} for any other discard
 */
public record DiscardFollowUp(List<UUID> remainingEachPlayerDiscards, UUID eachPlayerControllerId,
                              int eachPlayerAmount,
                              boolean targetOpponentsDiscardThenDraw,
                              Card sourceCard, CardEffect thenEffect,
                              AsEntersDiscardEntry asEntersEntry, List<UUID> discardedCardIds,
                              BattlefieldEntryRequest entryRequest,
                              GameData.SpellCastReplay castCostReplay,
                              CostKey castCostKey, List<UUID> ransomPicks) {

    public static final DiscardFollowUp NONE = new Builder().build();

    public DiscardFollowUp {
        remainingEachPlayerDiscards = List.copyOf(remainingEachPlayerDiscards);
        discardedCardIds = List.copyOf(discardedCardIds);
        ransomPicks = ransomPicks == null ? null : List.copyOf(ransomPicks);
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

    /** Goes on with {@code thenEffect}, as part of the ability of {@code sourceCard} that asks for the discard. */
    public static DiscardFollowUp thenEffect(Card sourceCard, CardEffect thenEffect) {
        Builder b = new Builder();
        b.sourceCard = sourceCard;
        b.thenEffect = thenEffect;
        return b.build();
    }

    /** Goes on with {@code entry} once every card discarded as its permanent enters is chosen. */
    public static DiscardFollowUp asEnters(AsEntersDiscardEntry entry) {
        Builder b = new Builder();
        b.asEntersEntry = entry;
        return b.build();
    }

    /** Completes a permanent's entry after the controller discards the required card. */
    public static DiscardFollowUp enteringPermanent(BattlefieldEntryRequest entryRequest) {
        Builder b = new Builder();
        b.entryRequest = entryRequest;
        return b.build();
    }

    /**
     * Whether this follow-up belongs to an "each player discards" queue. Such choices are collected
     * in APNAP order and discarded together once the queue drains (CR 101.4).
     */
    public boolean eachPlayerQueue() {
        return eachPlayerControllerId != null;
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

    /** Names a card to pay a ransom paid together, besides the {@code picked} ones; the choice discards nothing itself. */
    public static DiscardFollowUp ransomPick(List<UUID> picked) {
        Builder b = new Builder();
        b.ransomPicks = picked;
        return b.build();
    }

    /** Whether the choice only names its cards, which are discarded later, as an event of their own. */
    public boolean onlyNamesCards() {
        return castCostReplay != null || ransomPicks != null;
    }

    /** The same follow-up with the each-player remainder advanced past the current chooser. */
    public DiscardFollowUp withRemainingEachPlayer(List<UUID> remaining) {
        Builder b = toBuilder();
        b.remainingEachPlayerDiscards = remaining;
        return b.build();
    }

    public DiscardFollowUp withDiscardedCard(UUID cardId) {
        if (asEntersEntry == null) return this;
        Builder b = toBuilder();
        List<UUID> updatedCardIds = new ArrayList<>(discardedCardIds);
        updatedCardIds.add(cardId);
        b.discardedCardIds = updatedCardIds;
        return b.build();
    }

    private Builder toBuilder() {
        Builder b = new Builder();
        b.remainingEachPlayerDiscards = remainingEachPlayerDiscards;
        b.eachPlayerControllerId = eachPlayerControllerId;
        b.eachPlayerAmount = eachPlayerAmount;
        b.targetOpponentsDiscardThenDraw = targetOpponentsDiscardThenDraw;
        b.sourceCard = sourceCard;
        b.thenEffect = thenEffect;
        b.asEntersEntry = asEntersEntry;
        b.discardedCardIds = discardedCardIds;
        b.entryRequest = entryRequest;
        b.castCostReplay = castCostReplay;
        b.castCostKey = castCostKey;
        b.ransomPicks = ransomPicks;
        return b;
    }

    /**
     * Mutable staging for the factories and {@code with*} copies, so no caller lists the components positionally:
     * each sets only the components it changes and {@link #build()} is the one canonical-constructor call.
     */
    private static final class Builder {
        private List<UUID> remainingEachPlayerDiscards = List.of();
        private UUID eachPlayerControllerId;
        private int eachPlayerAmount;
        private boolean targetOpponentsDiscardThenDraw;
        private Card sourceCard;
        private CardEffect thenEffect;
        private AsEntersDiscardEntry asEntersEntry;
        private List<UUID> discardedCardIds = List.of();
        private BattlefieldEntryRequest entryRequest;
        private GameData.SpellCastReplay castCostReplay;
        private CostKey castCostKey;
        private List<UUID> ransomPicks;

        private DiscardFollowUp build() {
            return new DiscardFollowUp(remainingEachPlayerDiscards, eachPlayerControllerId, eachPlayerAmount,
                    targetOpponentsDiscardThenDraw, sourceCard, thenEffect, asEntersEntry, discardedCardIds,
                    entryRequest, castCostReplay, castCostKey, ransomPicks);
        }
    }
}
