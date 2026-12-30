package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Resolves several {@link CardEffect} steps in order, as if they were consecutive effects on the
 * same stack entry. The engine ({@code EffectResolutionService}) splices the steps into the entry's
 * live effect list when this effect is reached, so each step resolves through the ordinary loop —
 * pause/resume for async player input and nested wrappers work unchanged.
 *
 * <p><b>Semantics.</b> Steps resolve strictly in order with <em>no data flow between them</em>: there
 * is NO "if you do" contingency between steps. A step that no-ops (its target is gone, its condition
 * is unmet) does not stop the later steps — they still resolve. This is exactly how a flat list of
 * effects on one spell slot behaves, not the gated "if you do the first, then the second" of a
 * {@code MayEffect}-style contingency. An "if you do" is its own step that reads what an earlier step recorded
 * on the resolution scratchpad, e.g. {@code SequenceEffect.of(new SacrificeSelfEffect(),
 * new ConditionalEffect(HappenedThisWay.sacrificed(), new DrawCardEffect(1)))} (Dreamcatcher); a step
 * that ends on a pending departure holds the later steps until the departure is done.</p>
 *
 * <p><b>When to use.</b> Only when a single-effect wrapper must gate several steps as one unit
 * (e.g. {@code MayEffect(SequenceEffect.of(a, b))}, {@code ConditionalEffect(cond, SequenceEffect.of(a, b))},
 * {@code ClashEffect(SequenceEffect.of(a, b))}, {@code FlipCoinWinEffect(SequenceEffect.of(a, b))}), or when
 * several steps must stay a single atomic triggered ability on one trigger slot (trigger collectors push one
 * stack entry per slot effect, so a multi-step bundle on a trigger slot must be one effect). For a plain spell
 * or ability effect list, prefer flat {@code addEffect(...)} calls (the Act of Treason / Drain Life pattern) —
 * do NOT wrap them in a sequence. Every separate effect is its own damage event, so flat slot effects that deal
 * damage at the same time ("… and 2 damage to you") are added with {@code Card.addSimultaneousEffects}; inside a
 * wrapper or an activated ability's effect list, use {@link #simultaneous} instead.</p>
 *
 * <p><b>Two dispatch paths.</b> Most wrappers ({@code MayEffect}, {@code ConditionalEffect}, trigger slots)
 * route their child back through {@code EffectResolutionService}'s loop, so the splice above applies and steps
 * may pause/resume for async player input. {@code ClashEffect} and {@code FlipCoinWinEffect} instead dispatch
 * their win/branch reward <em>synchronously</em> (via each step's own handler, not the loop), so a
 * {@code SequenceEffect} used there must contain only synchronous steps (no async player-input pause between
 * steps). Sentry Oak's {@code ClashEffect(SequenceEffect.of(BoostEffect.self, RemoveKeywordEffect))} is the
 * canonical example — both steps resolve without interaction.</p>
 *
 * <p><b>Targeting.</b> {@link #targetSpec()} returns the first step with an explicitly declared
 * target, so at cast time the entry selects a single target for the sequence exactly as multiple
 * flat targeting effects on one slot share the entry's one target. An implicit source binding such
 * as {@link SacrificeSelfEffect} does not consume a target slot. A sequence bound to a target group
 * registers its spliced steps with that group; other target groups may be read by position.</p>
 *
 * <p>When used in an end-step trigger, the active end-step player is also carried in the stack
 * entry's {@code targetId}, allowing steps such as a {@link DrawCardEffect} for
 * {@link Subjects#triggeringPlayer()} to act on "that player".</p>
 */
public record SequenceEffect(List<CardEffect> steps, boolean optionalTarget, boolean simultaneous, boolean oneAction)
        implements CardEffect {

    public SequenceEffect(List<CardEffect> steps) {
        this(steps, false, false, false);
    }

    public SequenceEffect {
        steps = List.copyOf(steps);
        // One step is a sequence only to mark its target "up to one" ({@link #upToOneTarget}).
        if (steps.size() < (optionalTarget ? 1 : 2)) {
            throw new IllegalArgumentException("SequenceEffect requires at least two steps, got " + steps.size());
        }
    }

    /** Convenience factory: {@code SequenceEffect.of(stepA, stepB, ...)}. */
    public static SequenceEffect of(CardEffect... steps) {
        return new SequenceEffect(List.of(steps));
    }

    /**
     * Creates a sequence whose steps happen at the same time ("deals 4 damage to any target and 2
     * damage to you"). The steps still resolve one after another, but what they do is one event
     * (CR 603.2c): the damage they deal is one damage event (a lifelink source gains life once for all
     * of it, and a "whenever this deals damage" watcher sees one total), and the cards they move are
     * one batch of rules events ("return this card to its owner's hand and up to one creature card ...
     * to the battlefield" makes a "whenever one or more cards leave your graveyard" ability trigger once).
     * A step that stops for an answer splits the batch there. Steps of a plain sequence, like separate
     * effects, are separate events ("… Then …", or a second sentence).
     */
    public static SequenceEffect simultaneous(CardEffect... steps) {
        return new SequenceEffect(List.of(steps), false, true, false);
    }

    /**
     * The steps are one action a player is offered: "you may discard your hand and draw seven cards", "discard your hand,
     * then draw ...". A player who can't draw that many cards can't choose it (CR 121.2b, 121.3), while they may choose
     * the discard of a plain sequence, "you may discard your hand. If you do, draw ...". What follows the whole action
     * ("if you do, ...") is a later step of a sequence around this one.
     */
    public static SequenceEffect oneAction(CardEffect... steps) {
        return new SequenceEffect(List.of(steps), false, false, true);
    }

    /** Returns this sequence with its steps replaced, keeping every other setting. */
    public SequenceEffect withSteps(List<CardEffect> newSteps) {
        return new SequenceEffect(newSteps, optionalTarget, simultaneous, oneAction);
    }

    /**
     * Creates a sequence whose single declared target may be omitted ("up to one target"); one step is allowed, to
     * mark that step's target so.
     */
    public static SequenceEffect upToOneTarget(CardEffect... steps) {
        return new SequenceEffect(List.of(steps), true, false, false);
    }

    @Override
    public boolean hasAbilityResolutionCondition() {
        return steps.stream().anyMatch(CardEffect::hasAbilityResolutionCondition);
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return EffectResolution.graveyardTargets(steps);
    }

    /**
     * Its first step acts only on its targets, and each one after it does too or asks what a step before it did ("you
     * may exile up to two target creature cards. If you do, …").
     */
    @Override
    public boolean actsOnlyOnItsTargets() {
        return steps.getFirst().actsOnlyOnItsTargets() && steps.stream().allMatch(step -> step.actsOnlyOnItsTargets()
                || step instanceof ConditionalEffect conditional && conditional.condition() instanceof HappenedThisWay);
    }

    /**
     * Returns the first explicitly declared target in the sequence. Implicit source bindings such
     * as {@link SacrificeSelfEffect} do not consume a target slot; they are retained only when the
     * sequence has no explicit target at all.
     */
    @Override
    public TargetSpec targetSpec() {
        TargetSpec implicitSourceSpec = TargetSpec.NONE;
        for (CardEffect step : steps) {
            TargetSpec spec = step.targetSpec();
            if (spec.declaredTarget() != null) {
                return spec;
            }
            if (spec.selfTargeting()) {
                implicitSourceSpec = spec;
            }
        }
        return implicitSourceSpec;
    }

    /** As its first step that targets says. */
    @Override
    public boolean targetChosenAtRandom() {
        return steps.stream().filter(EffectResolution::declaresTarget).findFirst()
                .map(CardEffect::targetChosenAtRandom).orElse(false);
    }

    @Override
    public boolean hasOptionalTarget() {
        if (optionalTarget) return true;
        for (CardEffect step : steps) {
            if (step.targetSpec().declaredTarget() != null) {
                return step.hasOptionalTarget();
            }
        }
        return false;
    }

    /**
     * A step makes a reflexive ability that chooses the targets ("…, then when you do, …") and no other step declares
     * a target of its own: "put two +1/+1 counters on target creature. When you do, destroy …" chooses the creature as
     * the ability goes on the stack, and the reflexive ability its own target later.
     */
    @Override
    public boolean targetsChosenByReflexiveAbility() {
        return steps.stream().anyMatch(CardEffect::targetsChosenByReflexiveAbility)
                && steps.stream().noneMatch(step -> !step.targetsChosenByReflexiveAbility()
                && EffectResolution.declaresTarget(step));
    }

    @Override
    public Set<Class<? extends CardEffect>> grantedStaticEffectTypes() {
        return steps.stream().flatMap(step -> step.grantedStaticEffectTypes().stream())
                .collect(Collectors.toUnmodifiableSet());
    }
}
