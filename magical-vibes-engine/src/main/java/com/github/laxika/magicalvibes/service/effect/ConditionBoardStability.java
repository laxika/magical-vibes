package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PermanentsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.SourceIntensity;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Metalcraft;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceClassLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;

/**
 * Whether a {@link Condition} may be evaluated inside the CR 613 layered pass without making the
 * memoized board unsound.
 *
 * <p>{@code LayerSystemService.computeBoardFingerprint} hashes the inputs the pass reads —
 * battlefield permanents and their mutable fields, graveyards, exile, hand sizes, top-of-library
 * identity, active player, and floating effects. A condition reading anything else (poison counters,
 * the per-turn event trackers, combat state) would let a cached board hand back a
 * verdict that is no longer true. Such conditions stay outside the pass, where the static-bonus
 * assembly re-evaluates them on every query.
 *
 * <p><strong>Default-deny.</strong> An unlisted condition keeps the pre-existing legacy-additive
 * behavior, so introducing a condition can never silently make the board cache stale; the cost of
 * forgetting to list one is a missed optimization, not a wrong answer. Only conditions that can
 * currently reach the admission path are listed — widening the set is tracked in
 * agent-docs/STATIC_EVALUATION_MIGRATION.md (stage C).
 */
public final class ConditionBoardStability {

    private ConditionBoardStability() {
    }

    /** True when evaluating the condition reads only state the board fingerprint covers. */
    public static boolean readsOnlyFingerprintedState(Condition condition) {
        return switch (condition) {
            // Three or more controlled artifacts: battlefield membership plus each permanent's
            // type, and the static branch counts through StaticEffectSupport
            // .isArtifactForStaticFilter, which reads the in-flight layer-4 state (CR 613.1d).
            case Metalcraft ignored -> true;
            // A Class's level is part of the permanent's fingerprint.
            case SourceClassLevelAtLeast ignored -> true;
            // Impending and other alternate-cost statics read the source permanent's alternate-cost
            // flag, which is part of the permanent's fingerprint flags.
            case CastForAlternateCost ignored -> true;
            // Each permanent's tapped flag is part of the board fingerprint.
            case SourceIsTapped ignored -> true;
            case AmountComparison c -> readsOnlyFingerprintedState(c.amount()) && readsOnlyFingerprintedState(c.other());
            case NotControllerTurn ignored -> true;
            case ControllerTurn ignored -> true;
            case NotCondition c -> readsOnlyFingerprintedState(c.inner());
            case AllConditions c -> allStable(c.conditions());
            case AllOf c -> allStable(c.conditions());
            case AnyOf c -> allStable(c.conditions());
            default -> false;
        };
    }

    private static boolean readsOnlyFingerprintedState(DynamicAmount amount) {
        return switch (amount) {
            case Fixed ignored -> true;
            // "Five or more enchantments": battlefield membership plus each permanent's types and owner, when the
            // filter reads nothing else; the types come from the in-flight layer-4 states like metalcraft's. The
            // other scopes read who is attacked, targeted or chosen.
            case PermanentCount c -> !c.declaredAttackersOnly()
                    && (c.scope() == CountScope.CONTROLLER || c.scope() == CountScope.OPPONENTS
                    || c.scope() == CountScope.ANY_PLAYER)
                    && readsTypesOrOwner(c.filter());
            // Graveyard contents and the card identities/types they carry are hashed by the board fingerprint, and so
            // are the cards that just died and that a look back in time leaves out. The other scopes read who is
            // attacked, targeted or chosen.
            case CardsInGraveyard c -> c.scope() == CountScope.CONTROLLER || c.scope() == CountScope.OPPONENTS
                    || c.scope() == CountScope.ANY_PLAYER;
            // Counter quantities are part of the structural board fingerprint.
            case CountersOnSource ignored -> true;
            // Persistent card intensity is included in the board fingerprint.
            case SourceIntensity ignored -> true;
            // Devotion reads the mana costs of battlefield permanents, whose identities and
            // current mana-cost strings are included in the board fingerprint.
            case Devotion ignored -> true;
            // Each player's cards that entered this turn are hashed by the board fingerprint.
            case PermanentsEnteredBattlefieldThisTurn ignored -> true;
            default -> false;
        };
    }

    /**
     * True when the filter reads only card types and subtypes, which the static filter answers from the layered states,
     * and ownership, which it answers from the permanent's card and the fingerprinted record of stolen permanents (a
     * creature filter is left out: a creature count can read the static-bonus assembly).
     */
    private static boolean readsTypesOrOwner(PermanentPredicate filter) {
        return switch (filter) {
            case PermanentIsEnchantmentPredicate ignored -> true;
            case PermanentIsArtifactPredicate ignored -> true;
            case PermanentIsLandPredicate ignored -> true;
            case PermanentHasCardTypePredicate ignored -> true;
            case PermanentHasSubtypePredicate ignored -> true;
            case PermanentOwnedBySourceControllerPredicate ignored -> true;
            case PermanentNotPredicate p -> readsTypesOrOwner(p.predicate());
            case PermanentAllOfPredicate p -> p.predicates().stream().allMatch(ConditionBoardStability::readsTypesOrOwner);
            case PermanentAnyOfPredicate p -> p.predicates().stream().allMatch(ConditionBoardStability::readsTypesOrOwner);
            default -> false;
        };
    }

    private static boolean allStable(List<Condition> conditions) {
        return conditions.stream().allMatch(ConditionBoardStability::readsOnlyFingerprintedState);
    }
}
