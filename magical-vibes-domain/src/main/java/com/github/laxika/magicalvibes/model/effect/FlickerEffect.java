package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Map;
import java.util.Set;

/**
 * Exile permanent(s) and return them to the battlefield under their owner's control as new objects
 * (CR 400.7) — counters, attached Auras/Equipment and other state are lost, and tokens cease to
 * exist in exile (CR 111.7). When {@code returnUnderController} is true (Restoration Angel), the card returns
 * under the effect controller's control instead, keeping a stolen creature permanently. For a
 * self-flicker, this flag also distinguishes "under your control" from "under its owner's control."
 *
 * <p>Unifies the former {@code ExileTargetPermanentAndReturnAtEndStepEffect},
 * {@code ExileSelfAndReturnAtEndStepEffect},
 * {@code ExilePermanentsTargetPlayerControlsAndReturnAtStepEffect} and
 * {@code ExileTargetPermanentAndReturnImmediatelyEffect}. The {@link PermanentSubject} selects which
 * permanent(s) leave and the {@link ReturnTiming} selects whether they come back immediately or via
 * a delayed trigger at the beginning of the next {@code returnStep}.
 *
 * <p>The bonus fields ({@code bonusSubtype}/{@code bonusEffect}/{@code plusOnePlusOneCountersOnReturn})
 * apply when the permanent returns. The counter field is supported for both immediate and delayed
 * returns. When {@code bonusSubtype} is set with
 * {@code plusOnePlusOneCountersOnReturn}, counters apply only if the exiled permanent had that
 * subtype. {@code returnUnderController} is only meaningful for {@link ReturnTiming#IMMEDIATE}
 * TARGET flickers and self-flickers that return under the effect controller's control.
 * {@code returnAttacking} makes an immediate target flicker return tapped and attacking what
 * its controller chooses as it enters (CR 508.4). {@code grantHaste} gives each returning permanent
 * haste and is only meaningful for
 * {@link ReturnTiming#AT_STEP}. {@code chooseAnyNumber} makes a controller-scoped flicker prompt
 * for any number of matching permanents instead of selecting all of them. When
 * {@code returnAtControllerNextStep} is true, a delayed return waits for the effect controller's
 * next occurrence of the requested step.
 *
 * <p>Subjects: {@code target()} (the only one that declares a target, narrowed by {@code filter}; an immediate
 * flicker bound to several target groups exiles every target before any returns), {@code source()},
 * {@code triggering()}, {@code oneOf(source(), target())} (chosen as it resolves; its target is declared by the
 * ability), a {@code controlledBy} set (its filter lives in the subject; {@code chooseAnyNumber} needs
 * {@code controlledBy(you(), ...)}), {@code returnedThisResolution()}, the host-with-Auras shape
 * {@code allOf(attached(), attachmentsOf(attached(), Aura))} (see {@link #exilesHostWithAuras()}) and
 * {@code exiledThisResolution()} (returns the card an earlier {@link ReturnTiming#NONE} flicker of the same
 * resolution exiled), and an immediate flicker's {@code allOf(source(), thisWay(CHOOSE))} ("exile it and up to one
 * creature that saddled it this turn, then return those cards": every permanent leaves before any returns; Fortune,
 * Loyal Steed). A {@code null} subject is {@code target()}.
 */
public record FlickerEffect(
        PermanentSubject subject,
        PermanentPredicate filter,
        ReturnTiming timing,
        TurnStep returnStep,
        boolean returnTapped,
        CardSubtype bonusSubtype,
        CardEffect bonusEffect,
        int plusOnePlusOneCountersOnReturn,
        boolean returnUnderController,
        boolean grantHaste,
        boolean returnAtOwnerNextEndStep,
        boolean plusOnePlusOneCountersOnlyOnCreatures,
        int loyaltyCountersOnPlaneswalkersOnReturn,
        boolean addCounterIfReturnedUnderControllerOtherwiseTap,
        Set<Keyword> grantedKeywordsOnReturn,
        boolean chooseAnyNumber,
        boolean returnAtControllerNextStep,
        boolean addAdditionalEndStepIfFirst,
        CounterType counterTypeOnReturn,
        int counterAmountOnReturn,
        Set<CardSubtype> bonusSubtypes,
        boolean returnFaceDown,
        boolean returnAttacking, boolean tapOnImmediateReturn,
        boolean returnLandsTapped,
        Map<CounterType, Integer> countersOnReturn) implements AttachedPermanentSelfTargetingEffect {

    private static final PermanentPredicate AURA = new PermanentHasSubtypePredicate(CardSubtype.AURA);

    public FlickerEffect(
        PermanentSubject subject,
        PermanentPredicate filter,
        ReturnTiming timing,
        TurnStep returnStep,
        boolean returnTapped,
        CardSubtype bonusSubtype,
        CardEffect bonusEffect,
        int plusOnePlusOneCountersOnReturn,
        boolean returnUnderController,
        boolean grantHaste,
        boolean returnAtOwnerNextEndStep,
        boolean plusOnePlusOneCountersOnlyOnCreatures,
        int loyaltyCountersOnPlaneswalkersOnReturn,
        boolean addCounterIfReturnedUnderControllerOtherwiseTap,
        Set<Keyword> grantedKeywordsOnReturn,
        boolean chooseAnyNumber,
        boolean returnAtControllerNextStep,
        boolean addAdditionalEndStepIfFirst,
        CounterType counterTypeOnReturn,
        int counterAmountOnReturn,
        Set<CardSubtype> bonusSubtypes,
        boolean returnFaceDown,
        boolean returnAttacking) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect, plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste, returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures, loyaltyCountersOnPlaneswalkersOnReturn, addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn, chooseAnyNumber, returnAtControllerNextStep, addAdditionalEndStepIfFirst, counterTypeOnReturn, counterAmountOnReturn, bonusSubtypes, returnFaceDown, returnAttacking, false, false, Map.of());
    }

    public FlickerEffect(
            PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing, TurnStep returnStep,
            boolean returnTapped, CardSubtype bonusSubtype, CardEffect bonusEffect,
            int plusOnePlusOneCountersOnReturn, boolean returnUnderController, boolean grantHaste,
            boolean returnAtOwnerNextEndStep, boolean plusOnePlusOneCountersOnlyOnCreatures,
            int loyaltyCountersOnPlaneswalkersOnReturn,
            boolean addCounterIfReturnedUnderControllerOtherwiseTap,
            Set<Keyword> grantedKeywordsOnReturn, boolean chooseAnyNumber,
            boolean returnAtControllerNextStep, boolean addAdditionalEndStepIfFirst,
            CounterType counterTypeOnReturn, int counterAmountOnReturn,
            Set<CardSubtype> bonusSubtypes, boolean returnFaceDown, boolean returnAttacking,
            boolean tapOnImmediateReturn, boolean returnLandsTapped) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn,
                chooseAnyNumber, returnAtControllerNextStep, addAdditionalEndStepIfFirst,
                counterTypeOnReturn, counterAmountOnReturn, bonusSubtypes, returnFaceDown,
                returnAttacking, tapOnImmediateReturn, returnLandsTapped, Map.of());
    }

    public FlickerEffect(
            PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing, TurnStep returnStep,
            boolean returnTapped, CardSubtype bonusSubtype, CardEffect bonusEffect,
            int plusOnePlusOneCountersOnReturn, boolean returnUnderController, boolean grantHaste,
            boolean returnAtOwnerNextEndStep, boolean plusOnePlusOneCountersOnlyOnCreatures,
            int loyaltyCountersOnPlaneswalkersOnReturn,
            boolean addCounterIfReturnedUnderControllerOtherwiseTap,
            Set<Keyword> grantedKeywordsOnReturn, boolean chooseAnyNumber,
            boolean returnAtControllerNextStep, boolean addAdditionalEndStepIfFirst,
            CounterType counterTypeOnReturn, int counterAmountOnReturn,
            Set<CardSubtype> bonusSubtypes, boolean returnFaceDown, boolean returnAttacking,
            boolean tapOnImmediateReturn, Map<CounterType, Integer> countersOnReturn) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn,
                chooseAnyNumber, returnAtControllerNextStep, addAdditionalEndStepIfFirst,
                counterTypeOnReturn, counterAmountOnReturn, bonusSubtypes, returnFaceDown,
                returnAttacking, tapOnImmediateReturn, false, countersOnReturn);
    }


    public FlickerEffect {
        subject = subject == null ? Subjects.target() : subject;
        if (filter != null && !(subject instanceof PermanentSubject.Target)) {
            throw new IllegalArgumentException("A flicker filter restricts a target; a set keeps its filter in the subject: "
                    + subject);
        }
        if (chooseAnyNumber && !(subject instanceof PermanentSubject.ControlledBy controlledBy
                && controlledBy.players() instanceof PlayerSubject.You)) {
            throw new IllegalArgumentException("Choosing any number needs permanents you control: " + subject);
        }
        grantedKeywordsOnReturn = grantedKeywordsOnReturn == null
                ? Set.of()
                : Set.copyOf(grantedKeywordsOnReturn);
        bonusSubtypes = bonusSubtypes == null ? Set.of() : Set.copyOf(bonusSubtypes);
        countersOnReturn = countersOnReturn == null ? Map.of() : Map.copyOf(countersOnReturn);
    }

    public FlickerEffect(
            PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
            TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
            CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
            boolean returnUnderController, boolean grantHaste,
            boolean returnAtOwnerNextEndStep, boolean plusOnePlusOneCountersOnlyOnCreatures,
            int loyaltyCountersOnPlaneswalkersOnReturn,
            boolean addCounterIfReturnedUnderControllerOtherwiseTap,
            Set<Keyword> grantedKeywordsOnReturn, boolean chooseAnyNumber,
            boolean returnAtControllerNextStep, boolean addAdditionalEndStepIfFirst) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn,
                chooseAnyNumber, returnAtControllerNextStep, addAdditionalEndStepIfFirst,
                null, 0, Set.of(), false, false);
    }

    public FlickerEffect(
            PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
            TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
            CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
            boolean returnUnderController, boolean grantHaste,
            boolean returnAtOwnerNextEndStep,
            boolean plusOnePlusOneCountersOnlyOnCreatures,
            int loyaltyCountersOnPlaneswalkersOnReturn,
            boolean addCounterIfReturnedUnderControllerOtherwiseTap,
            Set<Keyword> grantedKeywordsOnReturn,
            boolean chooseAnyNumber,
            boolean returnAtControllerNextStep) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn,
                chooseAnyNumber, returnAtControllerNextStep, false);
    }

    public FlickerEffect(
            PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
            TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
            CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
            boolean returnUnderController, boolean grantHaste,
            boolean returnAtOwnerNextEndStep, boolean plusOnePlusOneCountersOnlyOnCreatures,
            int loyaltyCountersOnPlaneswalkersOnReturn,
            boolean addCounterIfReturnedUnderControllerOtherwiseTap,
            Set<Keyword> grantedKeywordsOnReturn, boolean chooseAnyNumber,
            boolean returnAtControllerNextStep, boolean addAdditionalEndStepIfFirst,
            CounterType counterTypeOnReturn, int counterAmountOnReturn,
            Set<CardSubtype> bonusSubtypes) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn,
                chooseAnyNumber, returnAtControllerNextStep, addAdditionalEndStepIfFirst,
                counterTypeOnReturn, counterAmountOnReturn, bonusSubtypes, false, false);
    }

    public FlickerEffect(
            PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
            TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
            CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
            boolean returnUnderController, boolean grantHaste,
            boolean returnAtOwnerNextEndStep, boolean plusOnePlusOneCountersOnlyOnCreatures,
            int loyaltyCountersOnPlaneswalkersOnReturn,
            boolean addCounterIfReturnedUnderControllerOtherwiseTap,
            Set<Keyword> grantedKeywordsOnReturn, boolean chooseAnyNumber,
            boolean returnAtControllerNextStep, boolean addAdditionalEndStepIfFirst,
            boolean returnAttacking) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn,
                chooseAnyNumber, returnAtControllerNextStep, addAdditionalEndStepIfFirst,
                null, 0, Set.of(), false, returnAttacking);
    }

    public FlickerEffect(PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
                         TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
                         CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
                         boolean returnUnderController, boolean grantHaste,
                         boolean returnAtOwnerNextEndStep,
                         boolean plusOnePlusOneCountersOnlyOnCreatures,
                         int loyaltyCountersOnPlaneswalkersOnReturn) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn, false, Set.of(), false, false);
    }

    public FlickerEffect(PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
                         TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
                         CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
                         boolean returnUnderController, boolean grantHaste,
                         boolean returnAtOwnerNextEndStep,
                         boolean plusOnePlusOneCountersOnlyOnCreatures,
                         int loyaltyCountersOnPlaneswalkersOnReturn,
                         boolean addCounterIfReturnedUnderControllerOtherwiseTap) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, plusOnePlusOneCountersOnlyOnCreatures,
                loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, Set.of(), false, false);
    }

    public FlickerEffect(PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
                         TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
                         CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
                         boolean returnUnderController, boolean grantHaste,
                         boolean returnAtOwnerNextEndStep) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste,
                returnAtOwnerNextEndStep, false, 0, false, Set.of(), false, false);
    }

    public FlickerEffect(PermanentSubject subject, PermanentPredicate filter, ReturnTiming timing,
                         TurnStep returnStep, boolean returnTapped, CardSubtype bonusSubtype,
                         CardEffect bonusEffect, int plusOnePlusOneCountersOnReturn,
                         boolean returnUnderController, boolean grantHaste) {
        this(subject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste, false, false, 0,
                false, Set.of(), false, false);
    }

    /** Exile target permanent, return it at the beginning of the next end step (Glimmerpoint Stag). */
    public static FlickerEffect exileTargetReturnAtEndStep() {
        return exileTargetReturnAtEndStep(false);
    }

    /** Exile target permanent, return it (tapped iff {@code returnTapped}) at the next end step (Mystifying Maze). */
    public static FlickerEffect exileTargetReturnAtEndStep(boolean returnTapped) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, returnTapped, null, null, 0, false, false);
    }

    /** Exile target permanent, return it at the next end step, and return lands tapped. */
    public static FlickerEffect exileTargetReturnAtEndStepWithLandsTapped() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, false, false,
                null, 0, Set.of(), false, false, false, true);
    }

    /** Exile target permanent, returning it under its owner's control at that owner's next end step. */
    public static FlickerEffect exileTargetReturnAtOwnerNextEndStep() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, 0, false, false, true);
    }

    /** Exile target permanent, return it at the beginning of the next end step with +1/+1 counters. */
    public static FlickerEffect exileTargetReturnAtEndStepWithCounters(int counters) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, counters, false, false);
    }

    public static FlickerEffect exileTargetReturnAtEndStepWithCounter(CounterType counterType) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, false, false,
                counterType, 1, Set.of(), false, false);
    }

    /** Exile target permanent, returning it at the next end step with the given counters. */
    public static FlickerEffect exileTargetReturnAtEndStepWithCounters(Map<CounterType, Integer> counters) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, false, false,
                null, 0, Set.of(), false, false, false, counters);
    }

    /** Exile target permanent, returning it with +1/+1 counters only if it is a creature. */
    public static FlickerEffect exileTargetReturnAtEndStepWithCreatureCounters(int counters) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, counters, false, false,
                false, true, 0);
    }

    public static FlickerEffect exileTargetReturnAtEndStepWithPlusOnePlusOneAndLoyaltyCounters(int counters) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, counters, false, false,
                false, true, counters, false, Set.of(), false, false);
    }

    /** Exile this permanent, return it under your control at the beginning of the next end step (Argent Sphinx). */
    public static FlickerEffect exileSelfReturnAtEndStep() {
        return new FlickerEffect(Subjects.source(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, 0, true, false);
    }

    /** Exile this permanent, return it tapped under its owner's control at the next end step. */
    public static FlickerEffect exileSelfReturnAtEndStepUnderOwnerControl(boolean returnTapped) {
        return new FlickerEffect(Subjects.source(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, returnTapped, null, null, 0, false, false);
    }

    /** Exile the target permanent, or this permanent when no target was announced. */
    public static FlickerEffect exileSelfOrTargetReturnAtControllerNextStep(TurnStep returnStep) {
        return new FlickerEffect(Subjects.oneOf(Subjects.source(), Subjects.target()), null, ReturnTiming.AT_STEP,
                returnStep, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, true);
    }

    /** Exile the enchanted creature and all Auras attached to it, returning them at the next end step. */
    public static FlickerEffect exileEnchantedCreatureAndAurasReturnAtEndStep() {
        return new FlickerEffect(
                Subjects.allOf(Subjects.attached(), Subjects.attachmentsOf(Subjects.attached(), AURA)), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, 0, false, false);
    }

    /**
     * Exile this permanent, immediately return it under the effect controller's control
     * (Deadeye Navigator granted ability — "Exile this creature, then return it to the battlefield
     * under your control").
     */
    public static FlickerEffect flickerSelfUnderYourControl() {
        return new FlickerEffect(Subjects.source(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, true, false);
    }

    /**
     * Exile the permanent the trigger event was about, then return it under its owner's control
     * (Gossip's Talent: "exile it, then return it to the battlefield under its owner's control").
     */
    public static FlickerEffect flickerTriggeringPermanent() {
        return new FlickerEffect(Subjects.triggering(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false);
    }

    /** Exile this permanent, then return it face down under its owner's control. */
    public static FlickerEffect flickerSelfFaceDown() {
        return new FlickerEffect(Subjects.source(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, false, false,
                null, 0, Set.of(), true, false);
    }

    /** Exile every permanent matching {@code filter} the target player controls, return each at {@code returnStep} (Sudden Disappearance). */
    public static FlickerEffect exilePlayersPermanentsReturnAtStep(PermanentPredicate filter, TurnStep returnStep) {
        return new FlickerEffect(Subjects.controlledBy(Subjects.targetPlayer(), filter), null, ReturnTiming.AT_STEP,
                returnStep, false, null, null, 0, false, false);
    }

    /**
     * Exile every permanent matching {@code filter} the effect's controller controls (no target) and
     * return them all together at the beginning of the next {@code returnStep}, hasted
     * (Legion's Initiative).
     */
    public static FlickerEffect exileControllersPermanentsReturnAtStepWithHaste(
            PermanentPredicate filter, TurnStep returnStep) {
        return new FlickerEffect(Subjects.controlledBy(Subjects.you(), filter), null, ReturnTiming.AT_STEP,
                returnStep, false, null, null, 0, false, true);
    }

    /** Exile every permanent matching {@code filter} and return them at the requested step. */
    public static FlickerEffect exileAllPlayersPermanentsReturnAtStep(
            PermanentPredicate filter, TurnStep returnStep) {
        return new FlickerEffect(Subjects.controlledBy(Subjects.eachPlayer(), filter), null, ReturnTiming.AT_STEP,
                returnStep, false, null, null, 0, false, false);
    }

    /** Exile any number of matching permanents you control and return them at the requested step. */
    public static FlickerEffect exileControllersAnyNumberPermanentsReturnAtStep(
            PermanentPredicate filter, TurnStep returnStep, boolean returnAtControllerNextStep) {
        return new FlickerEffect(Subjects.controlledBy(Subjects.you(), filter), null, ReturnTiming.AT_STEP,
                returnStep, false, null, null, 0, false, false, false, false, 0, false, Set.of(),
                true, returnAtControllerNextStep);
    }

    /** Exile target permanent and nothing more; pair with the two returns below (Gilraen, Dúnedain Protector). */
    public static FlickerEffect exileTargetOnly() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.NONE,
                TurnStep.END_STEP, false, null, null, 0, false, false);
    }

    /** Return the permanent this resolution already exiled, immediately, under its owner's control. */
    public static FlickerEffect returnEarlierExileNow() {
        return new FlickerEffect(Subjects.exiledThisResolution(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false);
    }

    /** Return the permanent this resolution already exiled at the next end step with the given counters. */
    public static FlickerEffect returnEarlierExileAtEndStepWithCounters(Map<CounterType, Integer> counters) {
        return new FlickerEffect(Subjects.exiledThisResolution(), null, ReturnTiming.AT_STEP,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, false, false,
                null, 0, Set.of(), false, false, false, counters);
    }

    /** Exile target permanent, immediately return it under its owner's control (Ghostly Flicker). */
    public static FlickerEffect flickerTarget() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false);
    }

    /** Exile target permanent, then return it tapped under its owner's control. */
    public static FlickerEffect flickerTargetReturningTapped() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, false, false, null, 0, Set.of(), false, false, true, false, Map.of());
    }

    /** Exile a target permanent matching {@code filter}, immediately return it under its owner's control. */
    public static FlickerEffect flickerTarget(PermanentPredicate filter) {
        return new FlickerEffect(Subjects.target(), filter, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false);
    }

    /** Immediately flicker a target and add an end step when resolving in the turn's first end step. */
    public static FlickerEffect flickerTargetWithAdditionalEndStep() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), false, false, true);
    }

    /** Exile any number of creatures you control, then return them under their owner's control (Another Round). */
    public static FlickerEffect flickerControllersAnyNumberCreatures() {
        return new FlickerEffect(Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, Set.of(), true, false);
    }

    /**
     * Exile target permanent, immediately return it under the effect controller's control
     * (Restoration Angel — keeps a temporarily stolen creature permanently).
     */
    public static FlickerEffect flickerTargetUnderYourControl() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, true, false);
    }

    /** Immediately returns a target matching the filter under the effect controller's control. */
    public static FlickerEffect flickerTargetUnderYourControl(PermanentPredicate filter) {
        return new FlickerEffect(Subjects.target(), filter, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, true, false);
    }

    /** Immediately returns the target under your control, tapped and attacking what you choose. */
    public static FlickerEffect flickerTargetUnderYourControlTappedAndAttacking() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, true, null, null, 0, true, false,
                false, false, 0, false, Set.of(), false, false, false, null, 0, Set.of(), false, true, false, false, Map.of());
    }

    /** Immediate flicker that returns the permanent with {@code counters} +1/+1 counters (Daydream). */
    public static FlickerEffect flickerTargetWithCounters(int counters) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, counters, false, false);
    }

    /** Immediate flicker that applies {@code bonusEffect} if the exiled permanent had {@code bonusSubtype} (Siren's Ruse). */
    public static FlickerEffect flickerTargetWithBonus(CardSubtype bonusSubtype, CardEffect bonusEffect) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, bonusSubtype, bonusEffect, 0, false, false);
    }

    public static FlickerEffect flickerTargetWithBonus(Set<CardSubtype> bonusSubtypes, CardEffect bonusEffect) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, bonusEffect, 0, false, false,
                false, false, 0, false, Set.of(), false, false, false,
                null, 0, bonusSubtypes, false, false);
    }

    /**
     * Immediate flicker that returns the permanent with {@code counters} +1/+1 counters only if it
     * had {@code bonusSubtype} (Essence Flux — Spirit gets a +1/+1 counter).
     */
    public static FlickerEffect flickerTargetWithBonusCounters(CardSubtype bonusSubtype, int counters) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, bonusSubtype, null, counters, false, false);
    }

    /** Immediate flicker that puts a counter on your return, otherwise taps the returned creature. */
    public static FlickerEffect flickerTargetWithControllerConditionalCounterOrTap() {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false, false, false, 0, true);
    }

    /** Immediate flicker that returns the permanent with the given keywords until end of turn. */
    public static FlickerEffect flickerTargetWithKeywords(Set<Keyword> keywords) {
        return new FlickerEffect(Subjects.target(), null, ReturnTiming.IMMEDIATE,
                TurnStep.END_STEP, false, null, null, 0, false, false,
                false, false, 0, false, keywords, false, false);
    }

    /** This flicker with a different subject and every other component unchanged. */
    public FlickerEffect withSubject(PermanentSubject newSubject) {
        return new FlickerEffect(newSubject, filter, timing, returnStep, returnTapped, bonusSubtype, bonusEffect,
                plusOnePlusOneCountersOnReturn, returnUnderController, grantHaste, returnAtOwnerNextEndStep,
                plusOnePlusOneCountersOnlyOnCreatures, loyaltyCountersOnPlaneswalkersOnReturn,
                addCounterIfReturnedUnderControllerOtherwiseTap, grantedKeywordsOnReturn, chooseAnyNumber,
                returnAtControllerNextStep, addAdditionalEndStepIfFirst, counterTypeOnReturn,
                counterAmountOnReturn, bonusSubtypes, returnFaceDown, returnAttacking, tapOnImmediateReturn,
                returnLandsTapped, countersOnReturn);
    }

    /**
     * Whether the subject is a permanent together with every Aura attached to it ("exile enchanted creature and all
     * Auras attached to it", Flickerform): the host returns first and the Auras return attached to it.
     */
    public boolean exilesHostWithAuras() {
        return subject instanceof PermanentSubject.AllOf allOf
                && allOf.subjects().size() == 2
                && allOf.subjects().get(1) instanceof PermanentSubject.AttachmentsOf attachments
                && attachments.permanents().equals(allOf.subjects().getFirst());
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject instanceof PermanentSubject.Target) {
            return TargetSpec.benign(TargetPredicates.permanent(), filter);
        }
        if (subject instanceof PermanentSubject.ControlledBy controlledBy && controlledBy.players().declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (subject instanceof PermanentSubject.Source || exilesHostWithAuras()) {
            return new TargetSpec(null, false, null, true, 1);
        }
        return TargetSpec.NONE;
    }
}
