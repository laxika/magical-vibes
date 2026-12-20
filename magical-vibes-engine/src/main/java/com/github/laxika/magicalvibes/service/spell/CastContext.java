package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastCostScope;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One attempt at casting a spell (CR 601.2): the values its {@link CastRequest} announces, read once when the attempt
 * begins, and what the attempt puts back when it ends. It lives for a single
 * {@code SpellCastingService.playCardInternalOnce} call and is not kept on {@link GameData}; a stopped cast is made
 * again from its request, not from this.
 *
 * <p>Every value is read from the request as it was when the attempt began, with two derived ones: {@code kicked} is
 * also true when a multikicker spell is announced with more than one target ({@link #kicked(GameData, UUID,
 * CastRequest)}), and {@code conspireCreatureIds} joins every conspire payment's creatures. {@code additional} holds
 * the objects the request names for the spell's own additional costs and {@code waterbendPaid} whether it pays its
 * waterbend cost, both worked out by {@link SpellCastingService}. Lists are passed on as the request holds them, null
 * where it may be null; the cast normalises them itself.
 *
 * @param beholdCostRevealedCard    the hand card the request reveals to waive the spell's explicit "behold a
 *                                  [subtype] or pay {N}" cost, or null (none, or a permanent was beheld); it is
 *                                  revealed as the spell becomes cast
 * @param scope                     what the attempt changed before its context was made, put back by {@link #close()}
 * @param assistanceTaps            the creatures and artifacts the cast taps for convoke, improvise or conspire
 * @param announcedAlternativeCostId the alternative cost the cast was announced with as the attempt began, which
 *                                  {@link #close()} puts back since the cast may name the one it falls back to
 */
record CastContext(GameData gameData, Player player, CastRequest request, int cardIndex, Integer xValue,
                   UUID targetId, Map<UUID, Integer> damageAssignments, List<UUID> targetIds,
                   List<UUID> convokeCreatureIds, Integer phyrexianLifeCount, boolean kicked,
                   boolean forceAlternateCostRequested, List<UUID> conspireCreatureIds, Integer modalXValue,
                   List<Integer> spliceHandCardIndices, List<UUID> imposedSacrificePermanentIds,
                   List<String> repeatedAdditionalCosts, boolean buyback, boolean overloaded,
                   CardSubtype beholdChosenSubtype, CardSubtype chosenCreatureType, boolean waterbendPaid,
                   boolean adventure, boolean giftPromised, UUID chosenAdditionalCostObjectId,
                   CastCosts.AdditionalCostObjects additional, SpellCastingService.CastAssistanceTaps assistanceTaps,
                   String announcedAlternativeCostId, Card beholdCostRevealedCard, Scope scope) {

    /**
     * The context of the attempt {@code scope} began, made once the objects the request names for the spell's
     * additional costs are known. It starts the attempt's assistance taps and snapshots the announced alternative cost
     * last, as the attempt's final step before the cast itself.
     */
    static CastContext of(GameData gameData, Player player, CastRequest request, Scope scope,
                          CastCosts.AdditionalCostObjects additional, boolean waterbendPaid,
                          Card beholdCostRevealedCard) {
        boolean kicked = kicked(gameData, player.getId(), request);
        List<UUID> conspireCreatureIds =
                CastCosts.conspirePayments(request.costPayments()).stream().flatMap(List::stream).toList();
        SpellCastingService.CastAssistanceTaps assistanceTaps = new SpellCastingService.CastAssistanceTaps();
        String announcedAlternativeCostId = gameData.announcedAlternativeCostId;
        return new CastContext(gameData, player, request, request.cardIndex(), request.xValue(),
                request.targetId(), request.damageAssignments(), request.targetIds(),
                request.convokeCreatureIds(), request.phyrexianLifeCount(), kicked,
                request.forceAlternateCost(), conspireCreatureIds, request.modalXValue(),
                request.payment(CastCosts.SPLICE_REVEAL).handCardIndices(),
                request.payment(CastCosts.IMPOSED_SACRIFICE).permanentIds(),
                request.repeatedAdditionalCosts(), request.buyback(), request.overloaded(),
                request.beholdChosenSubtype(), request.chosenCreatureType(), waterbendPaid,
                request.adventure(), request.giftPromised(), request.chosenAdditionalCostObjectId(),
                additional, assistanceTaps, announcedAlternativeCostId, beholdCostRevealedCard, scope);
    }

    /**
     * Whether the cast is kicked (CR 702.33d): as the request announces, or when the card in the casting zone (its
     * back face when {@code xValue} 1 picks a modal double-faced card's back) costs more per extra target and has
     * multikicker, and the request names more than one target, since each extra target is a kick.
     */
    private static boolean kicked(GameData gameData, UUID playerId, CastRequest request) {
        int cardIndex = request.cardIndex();
        Integer xValue = request.xValue();
        List<UUID> targetIds = request.targetIds();
        boolean kicked = request.kicked();
        List<Card> hand = gameData.castingSourceCards(playerId);
        if (hand != null && cardIndex >= 0 && cardIndex < hand.size()) {
            Card candidate = hand.get(cardIndex);
            if (candidate.isModalDoubleFaced() && candidate.getBackFaceCard() != null
                    && xValue != null && xValue == 1) {
                candidate = candidate.getBackFaceCard();
            }
            if (candidate.getAdditionalCostPerExtraTarget() > 0 && targetIds != null
                    && targetIds.size() > 1 && candidate.getCastingCosts().stream()
                    .anyMatch(effect -> effect instanceof RepeatableAdditionalManaCost repeated
                            && repeated.multikicker())) {
                kicked = true;
            }
        }
        return kicked;
    }

    /**
     * Ends the attempt, whether the spell was cast, stopped to ask a question or failed: puts back the announced
     * alternative cost, ends the announced X, drops what the cast kept on {@link GameData} for its cost modifiers
     * ({@link GameData#castInProgress}: the behold waiver, the flash surcharge, the minimum mana offset and the
     * permanents it sacrificed), the one place it is dropped, and puts back the caster's spending permissions as they
     * were before the attempt.
     */
    void close() {
        gameData.announcedAlternativeCostId = announcedAlternativeCostId;
        if (scope.announcedX()) {
            GameQueryService.endSpellCastX();
        }
        gameData.castInProgress = null;
        ManaSpendRules.restoreCastPermissions(gameData, player.getId(), scope.castPermissionsBefore());
    }

    /**
     * What an attempt changes as it begins, before the objects its request names for the spell's additional costs
     * are worked out: the caster's spending permissions it snapshots, to put back once the cast ends, whether it
     * announced X for the spell's mana cost (CR 601.2b), which cost checks read until the cast ends, and the
     * {@link GameData#castInProgress} scope it opens for the cast's cost modifiers.
     *
     * @param castPermissionsBefore the caster's spending permissions as the attempt began
     * @param announcedX            whether {@link #open} began the spell's X, which {@link CastContext#close()} ends
     */
    record Scope(ManaSpendPermissions castPermissionsBefore, boolean announcedX) {

        /**
         * Begins an attempt: opens the cast's cost-modifier scope, snapshots the caster's spending permissions, then
         * announces X when the request names a positive X for a card in the casting zone that is not modal
         * double-faced and whose mana cost has {X}. A cast begun while another is still in progress (a spell cast
         * while the first one's auto-pass resolves the stack) shares the open scope, and the first cast to end drops
         * it.
         */
        static Scope open(GameData gameData, UUID playerId, CastRequest request) {
            int cardIndex = request.cardIndex();
            Integer xValue = request.xValue();
            if (gameData.castInProgress == null) {
                gameData.castInProgress = new CastCostScope();
            }
            ManaSpendPermissions castPermissionsBefore = gameData.castSpendPermissions.get(playerId);
            boolean announcedX = false;
            if (xValue != null && xValue > 0) {
                List<Card> castingHand = gameData.castingSourceCards(playerId);
                if (castingHand != null && cardIndex >= 0 && cardIndex < castingHand.size()) {
                    Card xCandidate = castingHand.get(cardIndex);
                    if (!xCandidate.isModalDoubleFaced() && gameData.manaCostOf(xCandidate) != null
                            && gameData.manaCostOf(xCandidate).hasX()) {
                        GameQueryService.beginSpellCastX(xCandidate.getId(), xValue);
                        announcedX = true;
                    }
                }
            }
            return new Scope(castPermissionsBefore, announcedX);
        }
    }
}
