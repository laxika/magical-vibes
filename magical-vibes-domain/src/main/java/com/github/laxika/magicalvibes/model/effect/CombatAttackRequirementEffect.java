package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Set;
import java.util.UUID;

/**
 * A requirement that makes matching creatures attack each combat if able.
 *
 * <p>The predicate is evaluated live from the effect controller's perspective, so a requirement
 * can cover creatures that enter the battlefield after it resolves.</p>
 */
public interface CombatAttackRequirementEffect extends CardEffect {

    PermanentPredicate affectedPredicate();

    /** Whether this static requirement is currently active for its source permanent. */
    default boolean isActive(GameData gameData, Permanent sourcePermanent) {
        return true;
    }

    /**
     * A permanent whose presence under the source controller's control switches this static
     * requirement off ("... unless you control a creature named X"), or {@code null} for none.
     * Evaluated by the engine with the layered characteristics of the controller's permanents.
     */
    default PermanentPredicate exemptingControlledPermanent() {
        return null;
    }

    /** Whether this requirement ends when its source changes controllers. */
    default boolean endsWhenSourceControllerChanges() {
        return false;
    }

    /**
     * The players or permanents a matching creature must attack one of, or an empty set when any
     * legal attack target satisfies the requirement (several when the text names "an opponent with
     * the most life" and opponents tie).
     */
    default Set<UUID> requiredAttackTargetIds(GameData gameData, Permanent sourcePermanent) {
        return Set.of();
    }

    /**
     * Whether a matching creature also attacks a player other than the effect's controller if able, a second
     * requirement beside attacking at all (CR 701.15b).
     */
    default boolean requiresAttackAtOtherPlayerIfAble() {
        return false;
    }
}
