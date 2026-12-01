package com.github.laxika.magicalvibes.model.effect;

/**
 * Adds {@code count} additional combat phases directly after the phase it resolves in (CR 500.8), each followed by an
 * additional main phase when {@code followedByMainPhase} is set ("there is an additional combat phase followed by an
 * additional main phase", Relentless Assault) and with no main phase between them otherwise ("After this phase, there
 * is an additional combat phase", Finest Hour; "two additional combat phases", Full Throttle).
 *
 * @param count                           how many combat phases (or combat/main phase pairs) are added
 * @param followedByMainPhase             whether each added combat phase is followed by an additional main phase
 * @param additionalCombatBeginningEffect optional effect for each added combat phase: a delayed triggered ability at
 *                                        its beginning ("At the beginning of that combat, untap all creatures you
 *                                        control"), or a restriction on who can attack in it ("only land creatures can
 *                                        attack during that combat"), which applies during it
 * @param onlyDuringMainPhase             "After this main phase": adds nothing when it resolves outside a main phase
 * @param onlyTargetCreaturesCanAttack    whether only the resolving spell's targets can attack during each added
 *                                        combat (Last Night Together)
 * @param afterSecondMainPhase            the pairs come after the turn's second main phase even when it resolves in the
 *                                        first, and nothing is added after that point (World at War); only with
 *                                        {@code followedByMainPhase}
 */
public record AdditionalCombatPhaseEffect(int count, boolean followedByMainPhase,
                                          CardEffect additionalCombatBeginningEffect, boolean onlyDuringMainPhase,
                                          boolean onlyTargetCreaturesCanAttack, boolean afterSecondMainPhase)
        implements CardEffect {

    public AdditionalCombatPhaseEffect {
        if (afterSecondMainPhase && !followedByMainPhase) {
            throw new IllegalArgumentException("afterSecondMainPhase needs followedByMainPhase");
        }
    }

    /** {@code count} additional combat phases with no main phase between them. */
    public AdditionalCombatPhaseEffect(int count) {
        this(count, null);
    }

    /** {@code count} additional combat phases, each with {@code additionalCombatBeginningEffect}. */
    public AdditionalCombatPhaseEffect(int count, CardEffect additionalCombatBeginningEffect) {
        this(count, false, additionalCombatBeginningEffect, false, false, false);
    }

    /** {@code count} additional combat phases, each followed by an additional main phase. */
    public static AdditionalCombatPhaseEffect followedByMainPhase(int count) {
        return followedByMainPhase(count, null);
    }

    /** {@code count} combat/main phase pairs, each combat with {@code additionalCombatBeginningEffect}. */
    public static AdditionalCombatPhaseEffect followedByMainPhase(int count, CardEffect additionalCombatBeginningEffect) {
        return new AdditionalCombatPhaseEffect(count, true, additionalCombatBeginningEffect, false, false, false);
    }

    /** This effect worded "After this main phase": it adds nothing outside a main phase. */
    public AdditionalCombatPhaseEffect afterThisMainPhase() {
        return new AdditionalCombatPhaseEffect(count, followedByMainPhase, additionalCombatBeginningEffect, true,
                onlyTargetCreaturesCanAttack, afterSecondMainPhase);
    }

    /** This effect with only the resolving spell's targets able to attack during each added combat. */
    public AdditionalCombatPhaseEffect onlyTargetsCanAttack() {
        return new AdditionalCombatPhaseEffect(count, followedByMainPhase, additionalCombatBeginningEffect,
                onlyDuringMainPhase, true, afterSecondMainPhase);
    }

    /** This effect with its pairs added after the turn's second main phase. */
    public AdditionalCombatPhaseEffect afterTheSecondMainPhase() {
        return new AdditionalCombatPhaseEffect(count, followedByMainPhase, additionalCombatBeginningEffect,
                onlyDuringMainPhase, onlyTargetCreaturesCanAttack, true);
    }
}
