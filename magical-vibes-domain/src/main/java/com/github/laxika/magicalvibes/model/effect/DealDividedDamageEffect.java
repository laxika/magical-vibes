package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

import java.util.List;

/**
 * "Deals N damage divided … among … targets." — the unified divided/multi-target damage effect.
 *
 * <p>Collapses the former divided-damage family (Deal{Divided,Ordered,XDivided…}Damage… records)
 * onto a single record parameterised by {@link DivisionMode}:
 *
 * <ul>
 *   <li>{@code CHOSEN} — controller-announced division. Per-target amounts come from
 *       {@code StackEntry.damageAssignments} (Ignite Disorder, Fight with Fire kicked, Hail of
 *       Arrows, Huatli's −X); a triggered ability with {@link #etbAssignments} announces them as it is
 *       put on the stack (Inferno Titan, Bogardan Hellkite ETB; CR 603.3d).</li>
 *   <li>{@code EVEN} — {@code floor(totalDamage / targetCount)} to each target (Fireball).</li>
 *   <li>{@code ORDERED} — fixed {@link #orderedAmounts} assigned by target order (Cone of Flame,
 *       Arc Trail).</li>
 * </ul>
 *
 * @param totalDamage       the total to divide (CHOSEN/EVEN). Ignored for ORDERED (pass {@code null}).
 * @param orderedAmounts    fixed per-target amounts (ORDERED only; {@code null} otherwise).
 * @param mode              how the total is split.
 * @param targetRestriction narrows which permanents may be targeted, on top of the permanent
 *                          category implied by {@code canTargetPlayers} and
 *                          {@code canTargetPlaneswalkers}; {@code null}
 *                          adds no narrowing. Enforced through {@link #targetSpec()}.
 * @param maxTargets        maximum number of targets, {@code 0} = unbounded.
 * @param canTargetPlayers  whether players may be targeted (creatures and/or players).
 * @param canTargetPlaneswalkers whether planeswalkers may be targeted when players are not legal.
 * @param damagedCreaturesCantBlock    if {@code true}, creatures dealt damage this way can't block this turn.
 * @param etbAssignments    if {@code true} (CHOSEN only), a triggered ability's division, announced
 *                          as it is put on the stack (CR 603.3d): with a null target restriction
 *                          its controller announces the targets and division before priority, via
 *                          {@code StackedDividedDamageTriggerService}; with a restriction the
 *                          targets are the card's declared target group, divided as the enter
 *                          ability's targets are chosen ({@code ETBTokenTargetService}), and an
 *                          ability that reached the stack with targets but no division prompts for
 *                          amounts at resolution.
 * @param tapDamagedCreatures if {@code true}, each creature dealt damage this way is tapped.
 * @param damagedPlayersCantCastNoncreatureSpells if {@code true}, each player dealt damage this way
 *                          can't cast noncreature spells for the rest of the turn.
 * @param xValueDivisionPrompt if {@code true}, the resolution-time division is prompted target by
 *                          target with an X-value choice (Polukranos) instead of the list choice.
 * @param allowsZeroTargetsWithPositiveTotal if {@code true}, zero targets may be chosen even when the
 *                          total is positive: "any number of targets" and "up to N targets" (CR 107.1c,
 *                          115.6; Rolling Thunder, Shatterskull Smashing, a triggered ability's
 *                          {@code etbAssignments} division, Kuldotha Flamefiend). {@code false} for
 *                          "one, two, or three targets" ({@link #requiringTarget}, Arc Lightning).
 */
public record DealDividedDamageEffect(
        DynamicAmount totalDamage,
        List<Integer> orderedAmounts,
        DivisionMode mode,
        PermanentPredicate targetRestriction,
        int maxTargets,
        boolean canTargetPlayers,
        boolean damagedCreaturesCantBlock,
        boolean etbAssignments,
        boolean tapDamagedCreatures,
        boolean damagedPlayersCantCastNoncreatureSpells,
        boolean canTargetPlaneswalkers,
        boolean xValueDivisionPrompt,
        boolean allowsZeroTargetsWithPositiveTotal) implements CardEffect {

    public DealDividedDamageEffect(
            DynamicAmount totalDamage,
            List<Integer> orderedAmounts,
            DivisionMode mode,
            PermanentPredicate targetRestriction,
            int maxTargets,
            boolean canTargetPlayers,
            boolean damagedCreaturesCantBlock,
            boolean etbAssignments,
            boolean tapDamagedCreatures,
            boolean damagedPlayersCantCastNoncreatureSpells,
            boolean canTargetPlaneswalkers,
            boolean xValueDivisionPrompt) {
        this(totalDamage, orderedAmounts, mode, targetRestriction, maxTargets, canTargetPlayers,
                damagedCreaturesCantBlock, etbAssignments, tapDamagedCreatures,
                damagedPlayersCantCastNoncreatureSpells, canTargetPlaneswalkers,
                xValueDivisionPrompt, false);
    }

    public DealDividedDamageEffect(
            DynamicAmount totalDamage,
            List<Integer> orderedAmounts,
            DivisionMode mode,
            PermanentPredicate targetRestriction,
            int maxTargets,
            boolean canTargetPlayers,
            boolean damagedCreaturesCantBlock,
            boolean etbAssignments,
            boolean tapDamagedCreatures,
            boolean damagedPlayersCantCastNoncreatureSpells,
            boolean canTargetPlaneswalkers) {
        this(totalDamage, orderedAmounts, mode, targetRestriction, maxTargets, canTargetPlayers,
                damagedCreaturesCantBlock, etbAssignments, tapDamagedCreatures,
                damagedPlayersCantCastNoncreatureSpells, canTargetPlaneswalkers, false, false);
    }

    /**
     * Convenience constructor for the common case with neither of the two rider clauses (tapping
     * damaged creatures, locking damaged players out of noncreature spells).
     */
    public DealDividedDamageEffect(
            DynamicAmount totalDamage,
            List<Integer> orderedAmounts,
            DivisionMode mode,
            PermanentPredicate targetRestriction,
            int maxTargets,
            boolean canTargetPlayers,
            boolean damagedCreaturesCantBlock,
            boolean etbAssignments) {
        this(totalDamage, orderedAmounts, mode, targetRestriction, maxTargets, canTargetPlayers,
                damagedCreaturesCantBlock, etbAssignments, false, false, false);
    }

    public DealDividedDamageEffect(
            DynamicAmount totalDamage,
            List<Integer> orderedAmounts,
            DivisionMode mode,
            PermanentPredicate targetRestriction,
            int maxTargets,
            boolean canTargetPlayers,
            boolean damagedCreaturesCantBlock,
            boolean etbAssignments,
            boolean tapDamagedCreatures,
            boolean damagedPlayersCantCastNoncreatureSpells) {
        this(totalDamage, orderedAmounts, mode, targetRestriction, maxTargets, canTargetPlayers,
                damagedCreaturesCantBlock, etbAssignments, tapDamagedCreatures,
                damagedPlayersCantCastNoncreatureSpells, false);
    }

    /** This division among "any number of targets", which may be none (CR 107.1c, 115.6). */
    public DealDividedDamageEffect allowingNoTargets() {
        return withNoTargetsAllowed(true);
    }

    /**
     * This division among "one, two, or three targets" or another number that isn't zero (Arc Lightning, Meteor
     * Swarm): a positive total needs a target.
     */
    public DealDividedDamageEffect requiringTarget() {
        return withNoTargetsAllowed(false);
    }

    private DealDividedDamageEffect withNoTargetsAllowed(boolean allowed) {
        return new DealDividedDamageEffect(totalDamage, orderedAmounts, mode, targetRestriction, maxTargets,
                canTargetPlayers, damagedCreaturesCantBlock, etbAssignments, tapDamagedCreatures,
                damagedPlayersCantCastNoncreatureSpells, canTargetPlaneswalkers, xValueDivisionPrompt, allowed);
    }

    /**
     * X damage divided as you choose among any number of targets; each creature dealt damage this
     * way is tapped and each player dealt damage this way can't cast noncreature spells this turn
     * (Aurelia's Fury).
     */
    public static DealDividedDamageEffect xAmongAnyTargetsTapAndLockNoncreature() {
        return new DealDividedDamageEffect(
                new XValue(), null, DivisionMode.CHOSEN, null, 0, true, false, false, true, true)
                .allowingNoTargets();
    }

    /** Fixed total divided as you choose among any number of targets (creatures and/or players). */
    public static DealDividedDamageEffect chosenAmongAnyTargets(int totalDamage) {
        return new DealDividedDamageEffect(
                new Fixed(totalDamage), null, DivisionMode.CHOSEN, null, 0, true, false, false)
                .allowingNoTargets();
    }

    /**
     * Dynamic total divided as you choose among any number of targets (creatures and/or players),
     * where the total is computed from game state at cast time (Jaws of Stone — "X is the number of
     * Mountains you control as you cast this spell").
     */
    public static DealDividedDamageEffect chosenAmongAnyTargets(DynamicAmount totalDamage) {
        return new DealDividedDamageEffect(
                totalDamage, null, DivisionMode.CHOSEN, null, 0, true, false, false).allowingNoTargets();
    }

    /** Dynamic total divided as chosen among any number of targets at resolution. */
    public static DealDividedDamageEffect chosenAmongAnyTargetsAtResolution(DynamicAmount totalDamage) {
        return new DealDividedDamageEffect(
                totalDamage, null, DivisionMode.CHOSEN, new PermanentTruePredicate(), 0, true, false, true);
    }

    /** Fixed total divided as you choose among any number of target creatures. */
    public static DealDividedDamageEffect chosenAmongTargetCreatures(int totalDamage) {
        return new DealDividedDamageEffect(
                new Fixed(totalDamage), null, DivisionMode.CHOSEN,
                new PermanentIsCreaturePredicate(), 0, false, false, false).allowingNoTargets();
    }

    /** Dynamic total divided as you choose among any number of target creatures. */
    public static DealDividedDamageEffect chosenAmongTargetCreatures(DynamicAmount totalDamage) {
        return new DealDividedDamageEffect(
                totalDamage, null, DivisionMode.CHOSEN,
                new PermanentIsCreaturePredicate(), 0, false, false, false).allowingNoTargets();
    }

    /** Fixed total divided as you choose among any number of target creatures and planeswalkers. */
    public static DealDividedDamageEffect chosenAmongTargetCreaturesAndPlaneswalkers(int totalDamage) {
        return new DealDividedDamageEffect(
                new Fixed(totalDamage), null, DivisionMode.CHOSEN, null, 0,
                false, false, false, false, false, true).allowingNoTargets();
    }

    /**
     * Fixed total divided as you choose among any number of targets, resolved from the ETB
     * assignment buffer (Inferno Titan / Bogardan Hellkite). {@code maxTargets} bounds the split.
     */
    public static DealDividedDamageEffect chosenAmongAnyTargetsEtb(int totalDamage, int maxTargets) {
        return new DealDividedDamageEffect(
                new Fixed(totalDamage), null, DivisionMode.CHOSEN, null, maxTargets, false, false, true);
    }

    /**
     * Fixed total divided as you choose among any number of targets, which may be none (CR 115.6), announced as the
     * triggered ability is put on the stack ({@code StackedDividedDamageTriggerService}, CR 601.2d via CR 603.3d),
     * also behind a "you may [cost]. If you do" (Kuldotha Flamefiend). With no target chosen it deals no damage.
     */
    public static DealDividedDamageEffect chosenAmongAnyNumberOfAnyTargetsEtb(int totalDamage) {
        return chosenAmongAnyNumberOfAnyTargetsEtb(new Fixed(totalDamage));
    }

    /**
     * Dynamic total divided as you choose among any number of targets, which may be none (CR 115.6), announced as the
     * triggered ability is put on the stack, the total evaluated against its stack entry (Orca, Siege Demon's death
     * trigger, damage equal to its power as it last existed).
     */
    public static DealDividedDamageEffect chosenAmongAnyNumberOfAnyTargetsEtb(DynamicAmount totalDamage) {
        return new DealDividedDamageEffect(
                totalDamage, null, DivisionMode.CHOSEN, null, 0,
                true, false, true, false, false, false, false, true);
    }

    /** X damage divided as you choose among any number of target attacking creatures. */
    public static DealDividedDamageEffect xAmongAttackingCreatures() {
        return new DealDividedDamageEffect(
                new XValue(), null, DivisionMode.CHOSEN,
                new PermanentIsAttackingPredicate(), 0, false, false, false).allowingNoTargets();
    }

    /** X damage divided as you choose among any number of target creatures (Fire Covenant). */
    public static DealDividedDamageEffect xAmongTargetCreatures() {
        return new DealDividedDamageEffect(
                new XValue(), null, DivisionMode.CHOSEN,
                new PermanentIsCreaturePredicate(), 0, false, false, false).allowingNoTargets();
    }

    /** X damage divided as chosen at resolution among any number of target creatures. */
    public static DealDividedDamageEffect xAmongTargetCreaturesAtResolution() {
        return new DealDividedDamageEffect(
                new XValue(), null, DivisionMode.CHOSEN,
                new PermanentIsCreaturePredicate(), 0, false, false, true, false, false, false, true);
    }

    /**
     * X damage divided as you choose among any number of target creatures; creatures dealt damage
     * this way can't block this turn (Huatli, Warrior Poet).
     */
    public static DealDividedDamageEffect xAmongTargetCreaturesCantBlock() {
        return new DealDividedDamageEffect(
                new XValue(), null, DivisionMode.CHOSEN,
                new PermanentIsCreaturePredicate(), 0, false, true, false).allowingNoTargets();
    }

    /** X damage divided evenly (rounded down) among any number of targets (Fireball). */
    public static DealDividedDamageEffect xDividedEvenly() {
        return new DealDividedDamageEffect(
                new XValue(), null, DivisionMode.EVEN, null, 0, true, false, false);
    }

    /** Fixed damage assigned to targets in order (Cone of Flame, Arc Trail). */
    public static DealDividedDamageEffect ordered(List<Integer> orderedAmounts) {
        return new DealDividedDamageEffect(
                null, orderedAmounts, DivisionMode.ORDERED, null, 0, true, false, false);
    }

    @Override
    public TargetSpec targetSpec() {
        // An unrestricted triggered ability's targets are announced with its division as it is put on the
        // stack (StackedDividedDamageTriggerService). One with a restriction declares its targets.
        if (etbAssignments && targetRestriction == null) {
            return TargetSpec.NONE;
        }
        // What this effect may target is declared honestly: "any target" (CR 115.4 — a creature,
        // player or planeswalker) when players are legal, otherwise a creature narrowed by the
        // restriction. CHOSEN-mode targets ride on StackEntry.damageAssignments, so the validated
        // targetId is null; that tolerance comes from
        // EffectResolution.distributesAmountsAmongTargets, not from picking a category the spec
        // interpreter happens to no-op on.
        TargetPredicate declaredTarget = canTargetPlayers
                ? TargetPredicates.anyTarget()
                : canTargetPlaneswalkers
                        ? TargetPredicates.creatureOrPlaneswalker()
                        : TargetPredicates.creature();
        return new TargetSpec(declaredTarget, true, targetRestriction, false, 1);
    }

    /**
     * A triggered ability's division of damage among the card's declared target group is announced as its targets are
     * chosen, target by target, as it goes on the stack (CR 601.2d via CR 603.3d).
     */
    @Override
    public boolean dividesAmongTargetsAsItGoesOnTheStack() {
        return mode == DivisionMode.CHOSEN && etbAssignments && targetRestriction != null;
    }
}
