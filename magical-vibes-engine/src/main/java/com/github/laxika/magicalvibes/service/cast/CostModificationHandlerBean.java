package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ForetellCost;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.util.UUID;

/**
 * A self-contained, Spring-managed cast-cost modification handler.
 *
 * <p>Each cost-modifying static effect lives in its own {@code @Component} implementing this
 * interface (mirroring {@code StaticEffectHandlerBean}). The handler declares which
 * {@link CardEffect} type it handles via {@link #handledEffect()} and whether the effect is
 * read from the spell's own static effects ({@link #onSpellItself()}) or from static effects
 * on battlefield permanents (the default).
 *
 * <p>{@link #modifyCost} returns a signed generic-mana delta: positive means the spell costs
 * more, negative means it costs less, zero means this occurrence doesn't apply. The handler is
 * responsible for its own scoping (e.g. "only when the source permanent is controlled by the
 * casting player") via {@link CostModificationSource}.
 *
 * <p>Adding a new cost-modifier card means adding exactly one new handler class here —
 * {@code CastingCostService} picks it up automatically for both the UI cost preview and the
 * actual cast-time payment.
 */
public interface CostModificationHandlerBean {

    Class<? extends CardEffect> handledEffect();

    /**
     * True if this effect is carried by the spell being cast itself (e.g. "this spell costs
     * {1} less for each creature on the battlefield") rather than by a battlefield permanent.
     */
    default boolean onSpellItself() {
        return false;
    }

    int modifyCost(CostModificationContext context, CardEffect effect, CostModificationSource source);

    /**
     * Returns a signed generic-mana delta for a morph cost paid to turn a permanent face up.
     * Ordinary spell-cost modifiers do not affect morph costs unless they override this method.
     */
    default int modifyMorphCost(CostModificationContext context, CardEffect effect,
                                CostModificationSource source) {
        return 0;
    }

    /**
     * Returns a signed generic-mana delta for a cost paid to turn a face-down permanent face up.
     * Morph-only modifiers do not affect this channel unless they explicitly override it.
     */
    default int modifyTurnFaceUpCost(CostModificationContext context, CardEffect effect,
                                     CostModificationSource source) {
        return 0;
    }

    /**
     * Returns a signed generic-mana delta for an alternate cost explicitly affected by this
     * modifier. Ordinary cast-cost modifiers do not affect alternate costs unless they override
     * this method.
     */
    default int modifyAlternateCost(CostModificationContext context, CardEffect effect,
                                    CostModificationSource source) {
        return 0;
    }

    /**
     * Whether this modifier must be evaluated after ordinary cost increases and reductions.
     * Minimum-cost effects use this to apply their floor to the already-adjusted mana cost.
     */
    default boolean appliesAfterOtherCostModifiers() {
        return false;
    }

    /**
     * Evaluates a modifier that runs after ordinary modifiers. The accumulated delta includes
     * every earlier modifier in the current cast-cost calculation.
     */
    default int modifyCostAfterOtherModifiers(CostModificationContext context, CardEffect effect,
                                              CostModificationSource source, int accumulatedModifier) {
        return modifyCost(context, effect, source);
    }

    /**
     * Returns a colored mana-cost reduction for this occurrence, or {@code null} when the handler
     * does not provide one. The default keeps ordinary generic cost handlers unchanged.
     */
    default ManaCost coloredManaCostReduction(CostModificationContext context, CardEffect effect,
                                              CostModificationSource source) {
        return null;
    }

    /** Returns a non-generic mana-cost increase for this occurrence, or {@code null}. */
    default ManaCost coloredManaCostIncrease(CostModificationContext context, CardEffect effect,
                                             CostModificationSource source) {
        return null;
    }

    /**
     * Applies a replacement that changes how a mana cost may be paid, without changing its mana
     * value. The default leaves ordinary cost modifiers unaffected.
     */
    default ManaCost applyManaCostPaymentAlternatives(CostModificationContext context,
                                                       CardEffect effect,
                                                       CostModificationSource source,
                                                       ManaCost cost) {
        return cost;
    }

    /**
     * Whether a colored reduction may reduce generic mana after matching colored components are
     * exhausted. Ordinary colored-only reductions such as Ragemonger's default to false.
     */
    default boolean coloredReductionCanReduceGeneric() {
        return false;
    }

    /**
     * Effect-aware form used by wrapper handlers such as conditional cost modifiers.
     */
    default boolean coloredReductionCanReduceGeneric(CardEffect effect) {
        return coloredReductionCanReduceGeneric();
    }

    /**
     * Returns a signed generic-mana delta for an optional buyback cost. Ordinary cast-cost
     * modifiers do not affect buyback costs unless they override this method.
     */
    default int modifyBuybackCost(CostModificationContext context, CardEffect effect,
                                  CostModificationSource source) {
        return 0;
    }

    /**
     * Returns a signed generic-mana delta for the foretell special action. Ordinary spell-cost
     * modifiers do not affect foretell unless they override this method.
     */
    default int modifyForetellCost(GameData gameData, UUID playerId, CardEffect effect,
                                   CostModificationSource source) {
        return 0;
    }

    /**
     * Returns a signed generic-mana delta for a Room-door unlock cost. Ordinary spell-cost
     * modifiers do not affect Room-door unlocks unless they override this method.
     */
    default int modifyRoomUnlockCost(GameData gameData, UUID playerId, Card room,
                                     CardEffect effect, CostModificationSource source) {
        return 0;
    }

    /** Returns a foretell cost granted to the given card, or {@code null} when it is not eligible. */
    default ForetellCost grantedForetellCost(GameData gameData, UUID playerId,
                                         Card card,
                                         CardEffect effect, CostModificationSource source) {
        return null;
    }

    /** Whether this occurrence permits its controller to foretell during any player's turn. */
    default boolean allowsForetellDuringAnyTurn(GameData gameData, UUID playerId, CardEffect effect,
                                                CostModificationSource source) {
        return false;
    }
}
