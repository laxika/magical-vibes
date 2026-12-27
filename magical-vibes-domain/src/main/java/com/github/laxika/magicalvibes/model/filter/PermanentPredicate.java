package com.github.laxika.magicalvibes.model.filter;

/**
 * A predicate over a {@link com.github.laxika.magicalvibes.model.Permanent}. Predicates are
 * pure data — evaluation lives in the engine's {@code PredicateEvaluationService}, which
 * switches exhaustively over this sealed hierarchy so that a missing predicate is a compile
 * error rather than a silent runtime fallback.
 *
 * <p>A predicate belongs to the family of what it looks at and implements that family's interface; the evaluation
 * service has one switch for each. Where two fit, the first of this list is it: "power less than the source's power"
 * is about a power, "shares a name with a creature that attacked this turn" about a relation. The first word of the
 * name tells most of them.
 * <ol>
 * <li>{@link CombinedPermanentPredicate}: all of, any of, not, true</li>
 * <li>{@link PermanentPowerToughnessPredicate}: {@code Power..}, {@code Toughness..}, {@code BasePower..},
 *     {@code HasGreatestPower..}: the number compared, whatever with</li>
 * <li>{@link PermanentManaValuePredicate}: {@code ManaValue..}, {@code MaxManaValue..}, {@code MinManaValue..}:
 *     likewise</li>
 * <li>{@link PermanentRelationPredicate}: {@code ControlledBy..}, {@code OwnedBy..}, {@code Controller..},
 *     {@code Shares..}, {@code IsSource..}, {@code IsTarget..}: who has it, whether it is another object or shares
 *     something with it</li>
 * <li>{@link PermanentHistoryPredicate}: {@code ..ThisTurn}, {@code ..LastTurn}, {@code ..ThisCombat},
 *     {@code Cast..}: what it did, how it entered</li>
 * <li>{@link PermanentCombatPredicate}: {@code IsAttacking..}, {@code IsBlock..}, {@code Attacks..}: what it does in
 *     combat now</li>
 * <li>{@link PermanentStatePredicate}: tapped, face down, damaged, paired, its counters, its attachments and what it
 *     is attached to</li>
 * <li>{@link PermanentCharacteristicPredicate}: types, colors, name, keywords, abilities</li>
 * </ol>
 */
public sealed interface PermanentPredicate permits
        CombinedPermanentPredicate,
        PermanentPowerToughnessPredicate,
        PermanentManaValuePredicate,
        PermanentRelationPredicate,
        PermanentHistoryPredicate,
        PermanentCombatPredicate,
        PermanentStatePredicate,
        PermanentCharacteristicPredicate {
}
