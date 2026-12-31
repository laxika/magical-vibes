package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Puts counter(s) of the specified type on the permanents {@code subject} names: by default the targeted permanent
 * ("put a +1/+1 counter on target creature"), or a permanent named without targeting it:
 * {@link Subjects#source()} ("put a +1/+1 counter on this creature": {@link #onSelf(CounterType)} and its overloads),
 * {@link Subjects#triggering()} ("put a +1/+1 counter on it", the permanent the trigger event was about),
 * {@link Subjects#attached()} ("put a +1/+1 counter on enchanted creature", "on equipped creature"),
 * {@link Subjects#returned()} ("put a +1/+1 counter on that creature" after returning it to the battlefield) or
 * {@link Subjects#granter()} ("put an aim counter on this Equipment" in an ability the Equipment grants).
 *
 * <p>When the subject is {@code target()}, this is a targeting effect — the
 * permanent is chosen as a target when the spell or ability is cast. For lore counters on Sagas, this also
 * triggers the appropriate chapter ability per CR 715.2b. In that mode, {@code targetPredicate}
 * may further restrict which permanents are legal targets (honoured by the saga-chapter and
 * end-step targeting pipelines).</p>
 *
 * <p>"Put a +1/+1 counter on a creature you control" without a target is two steps, the choice and the counters on what
 * was chosen: {@link #onOneYouControl}.</p>
 *
 * <p>{@code amount} is the number of counters (a {@link DynamicAmount}: {@link Fixed} for a flat
 * count, {@code XValue()} for "X +1/+1 counters", …). For a target it is evaluated against the ability's source; for
 * a non-target subject against the named permanent ("equal to its power", "for each creature blocking it").
 * {@code regenerateIfSurvives} regenerates the target after placing counters when its toughness stays ≥ 1 (Gore
 * Vassal).</p>
 *
 * <p>{@link CounterType#CHOSEN} puts "a counter of that kind": the kind the resolution's choice of a kind of counter
 * chose ({@code ChooseOptionEffect.counterKindOn}), nothing when none was chosen.</p>
 *
 * <p>{@code resolutionCondition}, when non-null, gates counter placement at resolution: the
 * counters are only placed if the permanent matches the predicate then ("if it's legendary" —
 * Ancient Animus; "if it's blue" — the M13 Rings). Unlike {@code targetPredicate}, this does not restrict target
 * legality.</p>
 *
 * <p>A non-target subject declares no target, so shroud and hexproof don't stop it and a permanent that is gone at
 * resolution simply gets nothing. It takes no {@code targetPredicate},
 * {@code regenerateIfSurvives} or {@code optionalTarget}. A set ({@link PermanentSubject#isSet()}: "each creature you
 * control", {@link #onEachYouControl}, {@link #onEach}, {@link #onEachTargetPlayerControls}) is found once and its
 * amount worked out once, against the source as it is or last existed (CR 608.2h), unless
 * {@code amountForEachRecipient} ({@link #evaluatedForEach()}); "creatures target player controls" declares that
 * player as the effect's target.</p>
 *
 * <p>Every permanent the effect puts counters on is one placement event (CR 603.2c): "whenever you put one or more
 * +1/+1 counters on one or more other Heroes" and "whenever one or more loyalty counters are put on planeswalkers you
 * control" trigger once for the effect, each counter replacement still ordered per permanent by its controller
 * (CR 616.1).</p>
 *
 * <p>{@code placer} is who puts the counters, so the replacements and triggers that ask who puts them ("if you would
 * put", "if an opponent would put") see that player: the effect's controller ({@link Placer#CONTROLLER}), each
 * permanent's controller on it ({@link #placedByEachController()}) or each player who chose a permanent on what they
 * chose ({@link #placedByEachChooser()}).</p>
 *
 * <p>On {@link Subjects#source()} the effect keeps the self-targeting marker of an ability about its own source
 * (an activated ability's target is its source), unless the ability declares a target the counters don't go on:
 * {@code targetsPlayer} (a target player the amount counts for, {@link #onSelfCountingTargetPlayer}) or
 * {@code declaresPermanentTarget} (a target permanent another part of the ability reads,
 * {@link #onSelfWithTargetPermanent}). On a planar ability the source is the face-up plane or phenomenon.</p>
 */
public record PutCountersEffect(CounterType counterType, DynamicAmount amount,
                                                PermanentPredicate targetPredicate,
                                                boolean regenerateIfSurvives,
                                                PermanentPredicate resolutionCondition,
                                                boolean optionalTarget,
                                                PermanentSubject subject,
                                                Placer placer,
                                                boolean targetsPlayer,
                                                boolean declaresPermanentTarget,
                                                boolean amountForEachRecipient)
        implements CardEffect {

    /** Who puts the counters an effect puts. */
    public enum Placer {
        /** The effect's controller. */
        CONTROLLER,
        /**
         * Each permanent's controller, on that permanent ("target player puts a +1/+1 counter on each creature they
         * control", "each opponent may put a +1/+1 counter on each creature they control").
         */
        EACH_CONTROLLER,
        /**
         * The player the trigger event was about ("at the beginning of each player's upkeep, that player ... puts a
         * +1/+1 counter on it").
         */
        TRIGGERING_PLAYER,
        /**
         * Each player who chose in the resolution's choice step, on what they chose, one placement per choice ("each
         * player chooses a nonland permanent and puts a doom counter on it": a permanent two players chose gets a
         * placement from each).
         */
        EACH_CHOOSER
    }

    public PutCountersEffect {
        if (subject == null) {
            subject = Subjects.target();
        }
        if (placer == null) {
            placer = Placer.CONTROLLER;
        }
        if (placer == Placer.EACH_CONTROLLER && subject instanceof PermanentSubject.Target) {
            throw new IllegalArgumentException("Counters put by each controller name their permanents without a "
                    + "target");
        }
        if (placer == Placer.EACH_CHOOSER
                && !(subject instanceof PermanentSubject.ThisWay thisWay && thisWay.kind() == StepKind.CHOOSE)) {
            throw new IllegalArgumentException("Counters put by each chooser go on what was chosen this way: "
                    + subject);
        }
        if (amountForEachRecipient && !subject.isSet() && placer == Placer.CONTROLLER) {
            throw new IllegalArgumentException("Only a set's amount, or one each controller or chooser puts, is worked "
                    + "out for each of its permanents: " + subject);
        }
        if ((targetsPlayer || declaresPermanentTarget) && !(subject instanceof PermanentSubject.Source)) {
            throw new IllegalArgumentException("Only counters on the source declare a target they don't go on: "
                    + subject);
        }
        if (!(subject instanceof PermanentSubject.Target)
                && (targetPredicate != null || regenerateIfSurvives || optionalTarget)) {
            throw new IllegalArgumentException("A target restriction, regeneration and an optional "
                    + "target need the target subject: " + subject);
        }
    }

    /** A counter effect whose amount is worked out once for a set (CR 608.2h). */
    public PutCountersEffect(CounterType counterType, DynamicAmount amount,
                             PermanentPredicate targetPredicate,
                             boolean regenerateIfSurvives,
                             PermanentPredicate resolutionCondition,
                             boolean optionalTarget,
                             PermanentSubject subject,
                             Placer placer,
                             boolean targetsPlayer,
                             boolean declaresPermanentTarget) {
        this(counterType, amount, targetPredicate, regenerateIfSurvives, resolutionCondition,
                optionalTarget, subject, placer, targetsPlayer, declaresPermanentTarget, false);
    }

    /** A counter effect that declares no target besides its subject's. */
    public PutCountersEffect(CounterType counterType, DynamicAmount amount,
                             PermanentPredicate targetPredicate,
                             boolean regenerateIfSurvives,
                             PermanentPredicate resolutionCondition,
                             boolean optionalTarget,
                             PermanentSubject subject,
                             Placer placer) {
        this(counterType, amount, targetPredicate, regenerateIfSurvives, resolutionCondition,
                optionalTarget, subject, placer, false, false);
    }

    /** A counter effect whose counters the effect's controller puts. */
    public PutCountersEffect(CounterType counterType, DynamicAmount amount,
                                             PermanentPredicate targetPredicate,
                                             boolean regenerateIfSurvives,
                                             PermanentPredicate resolutionCondition,
                                             boolean optionalTarget,
                                             PermanentSubject subject) {
        this(counterType, amount, targetPredicate, regenerateIfSurvives, resolutionCondition,
                optionalTarget, subject, Placer.CONTROLLER);
    }

    /** The full constructor of a target counter effect. */
    public PutCountersEffect(CounterType counterType, DynamicAmount amount,
                                             PermanentPredicate targetPredicate,
                                             boolean regenerateIfSurvives,
                                             PermanentPredicate resolutionCondition,
                                             boolean optionalTarget) {
        this(counterType, amount, targetPredicate, regenerateIfSurvives, resolutionCondition,
                optionalTarget, null);
    }

    /** One counter of {@code counterType} on the permanent {@code subject} names. */
    public PutCountersEffect(PermanentSubject subject, CounterType counterType) {
        this(subject, counterType, new Fixed(1));
    }

    /** {@code count} counters of {@code counterType} on the permanent {@code subject} names. */
    public PutCountersEffect(PermanentSubject subject, CounterType counterType, int count) {
        this(subject, counterType, new Fixed(count));
    }

    /** {@code amount} counters of {@code counterType} on the permanent {@code subject} names. */
    public PutCountersEffect(PermanentSubject subject, CounterType counterType, DynamicAmount amount) {
        this(subject, counterType, amount, null);
    }

    /**
     * {@code amount} counters of {@code counterType} on the permanent {@code subject} names, only if it matches
     * {@code condition} as the effect resolves ("put a +1/+1 counter on equipped creature if it's blue").
     */
    public PutCountersEffect(PermanentSubject subject, CounterType counterType, DynamicAmount amount,
                                             PermanentPredicate condition) {
        this(counterType, amount, null, false, condition, false, subject);
    }

    public PutCountersEffect(CounterType counterType) {
        this(counterType, new Fixed(1), null, false, null, false);
    }

    public PutCountersEffect(CounterType counterType, int count) {
        this(counterType, new Fixed(count), null, false, null, false);
    }

    public PutCountersEffect(CounterType counterType, DynamicAmount amount) {
        this(counterType, amount, null, false, null, false);
    }

    /** Backward-compatible full constructor for a mandatory targeted counter effect. */
    public PutCountersEffect(CounterType counterType, DynamicAmount amount,
                                              PermanentPredicate targetPredicate,
                                              boolean regenerateIfSurvives,
                                              PermanentPredicate resolutionCondition) {
        this(counterType, amount, targetPredicate, regenerateIfSurvives,
                resolutionCondition, false);
    }

    public PutCountersEffect(CounterType counterType, int count, boolean regenerateIfSurvives) {
        this(counterType, new Fixed(count), null, regenerateIfSurvives, null, false);
    }

    /** "Put a [kind] counter on this [permanent]": one counter on the ability's source. */
    public static PutCountersEffect onSelf(CounterType counterType) {
        return onSelf(counterType, new Fixed(1));
    }

    /** "Put N [kind] counters on this [permanent]". */
    public static PutCountersEffect onSelf(CounterType counterType, int count) {
        return onSelf(counterType, new Fixed(count));
    }

    /**
     * "Put X [kind] counters on this [permanent]", {@code amount} evaluated as it resolves against the source
     * ({@code XValue()} for "{X}: put X tower counters on this").
     */
    public static PutCountersEffect onSelf(CounterType counterType, DynamicAmount amount) {
        return new PutCountersEffect(Subjects.source(), counterType, amount);
    }

    /**
     * {@link #onSelf(CounterType, DynamicAmount)} in an ability that targets a player the amount counts for ("put a
     * loyalty counter on this for each card in target opponent's hand").
     */
    public static PutCountersEffect onSelfCountingTargetPlayer(CounterType counterType, DynamicAmount amount) {
        return new PutCountersEffect(counterType, amount, null, false, null, false, Subjects.source(),
                Placer.CONTROLLER, true, false);
    }

    /**
     * {@link #onSelf(CounterType)} in an ability that targets a permanent another part of it reads ("if target
     * [permanent] has [quality], put a counter on this").
     */
    public static PutCountersEffect onSelfWithTargetPermanent(CounterType counterType) {
        return new PutCountersEffect(counterType, new Fixed(1), null, false, null, false, Subjects.source(),
                Placer.CONTROLLER, false, true);
    }

    /** Targeting effect for "put counters on up to one target permanent" triggered abilities. */
    public static PutCountersEffect upToOneTarget(CounterType counterType,
                                                                    DynamicAmount amount) {
        return new PutCountersEffect(counterType, amount, null, false, null, true);
    }

    /**
     * "Put N counters on it / that creature", "it" the stack entry's triggering permanent (the creature that
     * entered): not targeted, and placed wherever that permanent is as the ability resolves. Its controller orders
     * the counter replacements as for a target.
     */
    public static PutCountersEffect onTriggeringPermanent(CounterType counterType,
                                                                          DynamicAmount amount) {
        return new PutCountersEffect(Subjects.triggering(), counterType, amount);
    }

    /** {@link #onTriggeringPermanent(CounterType, DynamicAmount)} with a fixed count. */
    public static PutCountersEffect onTriggeringPermanent(CounterType counterType, int count) {
        return onTriggeringPermanent(counterType, new Fixed(count));
    }

    /** Targeting effect whose legal targets are restricted to permanents matching {@code targetPredicate}. */
    public static PutCountersEffect withTargetRestriction(CounterType counterType, int count,
                                                                          PermanentPredicate targetPredicate) {
        return new PutCountersEffect(counterType, new Fixed(count), targetPredicate, false, null, false);
    }

    /** As {@link #withTargetRestriction(CounterType, int, PermanentPredicate)}, with a count evaluated as it resolves. */
    public static PutCountersEffect withTargetRestriction(CounterType counterType, DynamicAmount amount,
                                                                          PermanentPredicate targetPredicate) {
        return new PutCountersEffect(counterType, amount, targetPredicate, false, null, false);
    }

    /**
     * Targeting effect that only places counters when the target matches {@code resolutionCondition}
     * at resolution ("put a +1/+1 counter on target creature you control if it's legendary" — Ancient
     * Animus). A non-matching permanent is still a legal target; the counters are simply not placed.
     */
    public static PutCountersEffect withResolutionCondition(CounterType counterType, int count,
                                                                            PermanentPredicate resolutionCondition) {
        return new PutCountersEffect(counterType, new Fixed(count), null, false, resolutionCondition, false);
    }

    /**
     * "Put N [kind] counters on a [permanent] you control": the controller chooses one of theirs matching {@code filter}
     * as this resolves, a lone one unasked, and puts the counters on it; with none, nothing happens. {@code label} names
     * what is chosen ("a creature you control"). "You may put" wraps it in a {@link MayEffect}.
     */
    public static SequenceEffect onOneYouControl(CounterType counterType, int count, PermanentPredicate filter,
                                                 String label) {
        return onOneYouControl(counterType, new Fixed(count), filter, label);
    }

    /** {@link #onOneYouControl(CounterType, int, PermanentPredicate, String)}, {@code amount} worked out as they are put. */
    public static SequenceEffect onOneYouControl(CounterType counterType, DynamicAmount amount,
                                                 PermanentPredicate filter, String label) {
        return SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), filter), label),
                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), counterType, amount));
    }

    /** "Put a [kind] counter on each [permanent] you control": {@code filter} the permanents. */
    public static PutCountersEffect onEachYouControl(CounterType counterType, int count, PermanentPredicate filter) {
        return onEachYouControl(counterType, new Fixed(count), filter);
    }

    /** "Put N [kind] counters on each [permanent] you control", {@code amount} worked out once (CR 608.2h). */
    public static PutCountersEffect onEachYouControl(CounterType counterType, DynamicAmount amount,
                                                     PermanentPredicate filter) {
        return new PutCountersEffect(Subjects.controlledBy(Subjects.you(), filter), counterType, amount);
    }

    /**
     * "Put a [kind] counter on each [permanent]" on every battlefield ("each creature", "each attacking creature",
     * "each other creature"): {@code filter} the permanents.
     */
    public static PutCountersEffect onEach(CounterType counterType, int count, PermanentPredicate filter) {
        return onEach(counterType, new Fixed(count), filter);
    }

    /** {@link #onEach(CounterType, int, PermanentPredicate)}, {@code amount} worked out once (CR 608.2h). */
    public static PutCountersEffect onEach(CounterType counterType, DynamicAmount amount, PermanentPredicate filter) {
        return new PutCountersEffect(Subjects.controlledBy(Subjects.eachPlayer(), filter), counterType, amount);
    }

    /**
     * "Put a [kind] counter on each [permanent] target player controls": the effect declares the player target (a
     * benign one), bound to the effect's target group when the card binds it.
     */
    public static PutCountersEffect onEachTargetPlayerControls(CounterType counterType, int count,
                                                               PermanentPredicate filter) {
        return new PutCountersEffect(Subjects.controlledBy(Subjects.targetPlayer(), filter), counterType,
                new Fixed(count));
    }

    /**
     * This effect putting counters of {@code kind}, everything else kept: what {@link CounterType#CHOSEN} ("a counter of
     * that kind", after {@code ChooseOptionEffect.counterKindOn}) puts once the kind is known.
     */
    public PutCountersEffect withCounterType(CounterType kind) {
        return new PutCountersEffect(kind, amount, targetPredicate,
                regenerateIfSurvives, resolutionCondition, optionalTarget, subject, placer,
                targetsPlayer, declaresPermanentTarget, amountForEachRecipient);
    }

    /** This effect on the permanent {@code subject} names, everything else kept. */
    public PutCountersEffect withSubject(PermanentSubject subject) {
        return new PutCountersEffect(counterType, amount, targetPredicate,
                regenerateIfSurvives, resolutionCondition, optionalTarget, subject, placer,
                targetsPlayer, declaresPermanentTarget, amountForEachRecipient);
    }

    /**
     * This effect with each permanent's controller putting the counters on it ("target player puts a +1/+1 counter on
     * each creature they control"), for a non-target subject.
     */
    public PutCountersEffect placedByEachController() {
        return withPlacer(Placer.EACH_CONTROLLER);
    }

    /** This effect with the player the trigger event was about ("that player") putting the counters. */
    public PutCountersEffect placedByTriggeringPlayer() {
        return withPlacer(Placer.TRIGGERING_PLAYER);
    }

    /**
     * This effect, on {@code Subjects.thisWay(StepKind.CHOOSE)}, with each player who chose putting {@code amount} on
     * what they chose, once for each choice ("each player chooses a nonland permanent and puts a doom counter on
     * it"), {@code amount} worked out against that permanent.
     */
    public PutCountersEffect placedByEachChooser() {
        return withPlacer(Placer.EACH_CHOOSER);
    }

    private PutCountersEffect withPlacer(Placer placer) {
        return new PutCountersEffect(counterType, amount, targetPredicate,
                regenerateIfSurvives, resolutionCondition, optionalTarget, subject, placer, targetsPlayer,
                declaresPermanentTarget, amountForEachRecipient);
    }

    /**
     * "Put a number of counters on each [permanent] equal to that permanent's [quality]": the amount worked out for
     * each permanent of the set, that permanent its source, instead of once for the whole set. Each permanent's amount
     * is also worked out for the player who puts the counters on it, as "they": with {@link #placedByEachController()}
     * or {@link #placedByEachChooser()} (called first), "each player who chose a second creature puts a number of
     * +1/+1 counters on the token they created equal to the power of the second creature they chose" over
     * {@code createdThisResolution()} with {@code NthChosenPower(2)} (Human-Time Lord Meta-Crisis).
     */
    public PutCountersEffect evaluatedForEach() {
        return new PutCountersEffect(counterType, amount, targetPredicate,
                regenerateIfSurvives, resolutionCondition, optionalTarget, subject, placer, targetsPlayer,
                declaresPermanentTarget, true);
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject instanceof PermanentSubject.Source) {
            if (targetsPlayer) {
                return TargetSpec.benign(TargetPredicates.player());
            }
            return declaresPermanentTarget ? TargetSpec.benign(TargetPredicates.permanent())
                    : new TargetSpec(null, false, null, true, 1);
        }
        if (subject.declaresPlayerTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        return subject.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.permanent(), targetPredicate) : TargetSpec.NONE;
    }

    /**
     * Binds the enchanted or equipped permanent as an Aura's or Equipment's activation is paid for, so a cost that
     * detaches the source (Krasis Incubation's "return this Aura to its owner's hand") does not lose it.
     */
    @Override
    public boolean resolvesAgainstAttachedPermanent() {
        return subject instanceof PermanentSubject.Attached;
    }

    @Override
    public boolean hasOptionalTarget() {
        return optionalTarget;
    }
}
