package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DivisionMode;
import com.github.laxika.magicalvibes.model.effect.PreventDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * How a cast divides damage, prevention and counters among its targets (CR 601.2d): finds the effect of the spell that
 * divides, and checks the division its caster announced before anything is paid.
 */
@Service
@RequiredArgsConstructor
public class CastDivision {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;
    private final TargetabilityService targetabilityService;
    private final com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;
    private final com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    /**
     * Checks how an instant or sorcery divides its damage, its damage prevention or its counters among its targets
     * ({@link CastContext#damageAssignments}): announced as it is cast (CR 601.2d), so before any of its costs is paid.
     * X is the one its costs will leave it ({@link #xOnceCostsArePaid}). Does nothing for a permanent spell, a spell
     * cast face down or one that divides nothing.
     *
     * @throws IllegalStateException when the division isn't a legal one
     */
    void checkDivision(CastContext ctx, CastFaceChoice face, PreparedSpell prepared, SpellChoices choices,
                               CastTargets targets) {
        GameData gameData = ctx.gameData();
        Card castFace = choices.castFace();
        if (face.castingFaceDown()
                || !castFace.hasType(CardType.INSTANT) && !castFace.hasType(CardType.SORCERY)
                && !castFace.hasType(CardType.EMBLEM)) {
            return;
        }
        UUID playerId = ctx.player().getId();
        boolean kicked = ctx.kicked();
        Map<UUID, Integer> damageAssignments = ctx.damageAssignments() == null ? Map.of() : ctx.damageAssignments();
        Card card = prepared.card();
        List<CardEffect> filteredSpellEffects = choices.filteredSpellEffects();
        List<CardEffect> targetingSpellEffects = targets.targetingSpellEffects;
        UUID targetId = targets.targetId;
        int resolvedXValue = xOnceCostsArePaid(gameData, choices);
        if (kicked && !damageAssignments.isEmpty() && findKickedDividedDamageEffect(filteredSpellEffects) != null) {
            // Kicked spell with divided damage among any targets (e.g. Fight with Fire)
            DealDividedDamageEffect dividedEffect = findKickedDividedDamageEffect(filteredSpellEffects);
            int expectedTotal = ((Fixed) dividedEffect.totalDamage()).value();
            int totalDamage = damageAssignments.values().stream().mapToInt(Integer::intValue).sum();
            if (totalDamage != expectedTotal) {
                throw new IllegalStateException("Damage assignments must sum to " + expectedTotal);
            }
            // Each announced assignment target (CR 601.2d) has to be legal for the effect. The
            // restriction is evaluated from what the effect declares rather than re-implemented,
            // so this cast-time gate cannot drift from enumeration, and it is layer-aware
            // (CR 613.1d): a planeswalker a type-replacing effect turned into a land is no
            // longer an any target (CR 115.4).
            PermanentPredicate assignmentRestriction =
                    dividedEffect.targetSpec().targetPredicate().permanentRestriction().orElseThrow();
            FilterContext assignmentContext = new FilterContext(gameData, card.getId(), playerId, null, null);
            TargetSource source = targetabilityService.spell(gameData, card, playerId, List.of(dividedEffect), null);
            for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                UUID target = assignment.getKey();
                boolean isPlayer = gameData.playerIds.contains(target);
                if (!isPlayer) {
                    Permanent perm = gameQueryService.findPermanentById(gameData, target);
                    if (perm == null) {
                        throw new IllegalStateException("Invalid target");
                    }
                    if (!predicateEvaluationService.matchesPermanentPredicate(
                            perm, assignmentRestriction, assignmentContext)) {
                        throw new IllegalStateException(
                                "Target must be a creature, planeswalker, battle, or player");
                    }
                    targetabilityService.reason(gameData, perm, source)
                            .ifPresent(reason -> { throw new GameActionException(reason); });
                }
                if (assignment.getValue() <= 0) {
                    throw new IllegalStateException("Each damage assignment must be positive");
                }
            }
        } else if (findChosenCounterDistribution(filteredSpellEffects) != null) {
            // "Distribute X counters among any number of target creatures" (Spoils of War; Grove's
            // Bounty's announced X). X is evaluated from game state and the announced X as the spell is cast; each target needs at least one
            // counter, so X is also the effective cap on the number of targets. X = 0 means no
            // legal division exists, so the spell is cast with no targets and resolves doing
            // nothing. Per-target amounts ride on damageAssignments, like divided damage.
            DistributeCountersAmongTargetsEffect distributeCounters =
                    findChosenCounterDistribution(filteredSpellEffects);
            int expectedTotal = amountEvaluationService.evaluate(gameData, distributeCounters.total(),
                    com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId,
                            resolvedXValue));
            if (damageAssignments.isEmpty() && expectedTotal > 0
                    && !distributeCounters.allowsNoTargets()) {
                throw new IllegalStateException("At least one counter assignment is required");
            }
            int assignedTotal = damageAssignments.values().stream().mapToInt(Integer::intValue).sum();
            if (!damageAssignments.isEmpty() && assignedTotal != expectedTotal) {
                throw new IllegalStateException("Counter assignments must sum to " + expectedTotal);
            }
            FilterContext assignmentContext = FilterContext.of(gameData)
                    .withSourceCardId(card.getId())
                    .withSourceControllerId(playerId);
            TargetSource source = targetabilityService.spell(gameData, card, playerId, List.of(distributeCounters),
                    card.getTargetFilter());
            for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                if (target == null || distributeCounters.targetRestriction() == null
                        && !gameQueryService.isCreature(gameData, target)) {
                    throw new IllegalStateException("All targets must be creatures");
                }
                if (card.getTargetFilter() != null) {
                    GameActionException.throwIfPresent(predicateEvaluationService.checkTargetFilter(
                            card.getTargetFilter(), target, assignmentContext));
                }
                if (distributeCounters.targetRestriction() != null
                        && !predicateEvaluationService.matchesPermanentPredicate(
                        target, distributeCounters.targetRestriction(), assignmentContext)) {
                    throw new IllegalStateException("Target is not a legal target");
                }
                targetabilityService.reason(gameData, target, source)
                        .ifPresent(reason -> { throw new GameActionException(reason); });
                if (assignment.getValue() <= 0) {
                    throw new IllegalStateException("Each counter assignment must be positive");
                }
            }
        } else if (EffectResolution.needsDamageDistribution(targetingSpellEffects)) {
            // Validate damage assignments for damage distribution spells. No assignments are legal for
            // "any number of targets", and otherwise only when the total is 0 (X = 0).
            PreventDividedDamageEffect preventDivided = targetingSpellEffects.stream()
                    .filter(PreventDividedDamageEffect.class::isInstance)
                    .map(PreventDividedDamageEffect.class::cast)
                    .findFirst().orElse(null);
            if (preventDivided != null) {
                // "Prevent the next N damage ... to any number of targets, divided as you choose"
                // (Remedy). Per-target shield amounts ride on damageAssignments; each target needs
                // at least 1, so N is the effective cap on the number of targets.
                validateDividedPreventionAssignments(gameData, card, playerId,
                        damageAssignments, preventDivided);
            } else {
                DealDividedDamageEffect dividedEffect =
                        findChosenDividedDamageEffectForCast(
                                gameData, playerId, filteredSpellEffects, resolvedXValue, kicked);

                if (card.hasXScaledTargets()
                        && (damageAssignments.size() < card.getEffectiveMinTargets(resolvedXValue)
                        || damageAssignments.size() > card.getEffectiveMaxTargets(resolvedXValue))) {
                    throw new IllegalStateException("Incorrect number of targets for X");
                }

                if (dividedEffect != null) {
                    validateDividedDamageTargetability(gameData, card, playerId,
                            damageAssignments, dividedEffect);
                }

                int totalDamage = damageAssignments.values().stream().mapToInt(Integer::intValue).sum();

                if (dividedEffect != null && dividedEffect.totalDamage() instanceof Fixed fixedTotal) {
                    // Fixed-damage divided damage spell (e.g. Ignite Disorder, Pyrotechnics).
                    // "Any number of targets" may be none (CR 107.1c, 115.6), as may an X-scaled target count with
                    // X = 0; "one, two, or three targets" needs one.
                    boolean zeroTargetsChosen = damageAssignments.isEmpty()
                            && (dividedEffect.allowsZeroTargetsWithPositiveTotal()
                            || dividedEffect.maxTargets() == 0 && resolvedXValue == 0
                            && card.getTargetGroups().stream().anyMatch(st -> st.isXScaled()));
                    if (totalDamage != fixedTotal.value() && !zeroTargetsChosen) {
                        throw new IllegalStateException("Damage assignments must sum to " + fixedTotal.value());
                    }
                    boolean canTargetPlayers = dividedEffect.canTargetPlayers();
                    // Unbounded (maxTargets 0) among any number of targets: each target needs at
                    // least 1 damage, so the total damage is the effective cap (Pyrotechnics).
                    // A player target group belongs to a separate effect (Fiery Justice's
                    // "target opponent gains 5 life"), so it must not cap the damage targets.
                    boolean cardTargetGroupIsDamage = card.getMaxTargets() > 0
                            && !(card.getTargetFilter() instanceof PlayerPredicateTargetFilter);
                    int maxTargets = dividedEffect.maxTargets() > 0 ? dividedEffect.maxTargets()
                            : (cardTargetGroupIsDamage ? card.getMaxTargets() : fixedTotal.value());
                    if (damageAssignments.size() > maxTargets) {
                        throw new IllegalStateException("Too many targets");
                    }
                    for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                        boolean isPlayer = gameData.playerIds.contains(assignment.getKey());
                        if (isPlayer) {
                            if (!canTargetPlayers) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                        } else {
                            Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                            if (target == null || !isValidDividedDamagePermanentTarget(gameData, target,
                                    dividedEffect)) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                            if (card.getTargetFilter() != null
                                    && !(card.getTargetFilter() instanceof PlayerPredicateTargetFilter)) {
                                GameActionException.throwIfPresent(
                                        predicateEvaluationService.checkTargetFilter(card.getTargetFilter(), target, FilterContext.of(gameData)));
                            }
                            if (dividedEffect.targetRestriction() != null
                                    && !predicateEvaluationService.matchesPermanentPredicate(
                                    gameData, target, dividedEffect.targetRestriction())) {
                                throw new IllegalStateException("Illegal target for divided damage");
                            }
                        }
                        if (assignment.getValue() <= 0) {
                            throw new IllegalStateException("Each damage assignment must be positive");
                        }
                    }
                } else if (dividedEffect != null
                        && !(dividedEffect.totalDamage() instanceof Fixed)) {
                    // Dynamic total divided as you choose among any number of targets, read as the spell is
                    // cast: for its madness cost when a resolution cast names it (Avacyn's Judgment, CR 702.35a).
                    int expectedTotal = amountEvaluationService.evaluate(gameData,
                            dividedEffect.totalDamage(),
                            com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId,
                                    resolvedXValue, castForMadnessCost(gameData, playerId)));
                    // "Any number of targets" may be none, whatever the total (CR 107.1c, 115.6).
                    boolean zeroTargetsChosen = damageAssignments.isEmpty()
                            && dividedEffect.allowsZeroTargetsWithPositiveTotal();
                    if (totalDamage != expectedTotal && !zeroTargetsChosen) {
                        throw new IllegalStateException("Damage assignments must sum to " + expectedTotal);
                    }
                    if (dividedEffect.maxTargets() > 0
                            && damageAssignments.size() > dividedEffect.maxTargets()) {
                        throw new IllegalStateException("Too many targets");
                    }
                    for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                        UUID assignedTargetId = assignment.getKey();
                        boolean isPlayer = gameData.playerIds.contains(assignedTargetId);
                        if (isPlayer) {
                            if (!dividedEffect.canTargetPlayers()) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                        } else {
                            Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
                            if (target == null) {
                                throw new IllegalStateException("Invalid target");
                            }
                            if (!isValidDividedDamagePermanentTarget(gameData, target, dividedEffect)) {
                                throw new IllegalStateException("All targets must be creatures");
                            }
                            if (dividedEffect.targetRestriction() != null
                                    && !predicateEvaluationService.matchesPermanentPredicate(
                                    gameData, target, dividedEffect.targetRestriction())) {
                                throw new IllegalStateException("Illegal target for divided damage");
                            }
                        }
                        if (assignment.getValue() <= 0) {
                            throw new IllegalStateException("Each damage assignment must be positive");
                        }
                    }
                } else {
                    // Damage divided among target creatures — restriction comes from
                    // DealDividedDamageEffect.targetRestriction (Hail of Arrows: attacking;
                    // Fire Covenant: any creature; Rock Slide: attacking/blocking without flying).
                    // Dynamic totals such as Volcanic Wind's battlefield creature count are
                    // evaluated in the same cast-time context as X-based totals.
                    int expectedTotal = dividedEffect == null
                            ? resolvedXValue
                            : amountEvaluationService.evaluate(gameData,
                                    dividedEffect.totalDamage(),
                                    com.github.laxika.magicalvibes.service.effect.AmountContext
                                            .forCasting(playerId, resolvedXValue));
                    if (totalDamage != expectedTotal) {
                        throw new IllegalStateException("Damage assignments must sum to " + expectedTotal);
                    }
                    for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
                        Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                        if (target == null || !gameQueryService.isCreature(gameData, target)) {
                            throw new IllegalStateException("All targets must be creatures");
                        }
                        if (dividedEffect != null && dividedEffect.targetRestriction() != null
                                && !predicateEvaluationService.matchesPermanentPredicate(
                                        gameData, target, dividedEffect.targetRestriction())) {
                            throw new IllegalStateException("Illegal target for divided damage");
                        }
                        if (assignment.getValue() <= 0) {
                            throw new IllegalStateException("Each damage assignment must be positive");
                        }
                    }
                }
            }
            // A divided-damage spell may also target a player with a separate effect ("Target
            // opponent gains 5 life" — Fiery Justice). That target rides on targetId, is
            // validated against the card's player filter here, and is carried on the stack
            // entry alongside the damage assignments.
            if (card.getTargetFilter() instanceof PlayerPredicateTargetFilter playerFilter) {
                GameActionException.throwIfPresent(
                        targetLegalityService.checkSpellPlayerTarget(gameData, targetId, playerId, card, playerFilter));
            }
        }
    }

    /**
     * The X an instant or sorcery has once its costs are paid: the one announced, or the mana value of the permanent a
     * sacrifice that sets X names.
     */
    private int xOnceCostsArePaid(GameData gameData, SpellChoices choices) {
        return choices.additionalCosts().parts().stream()
                .filter(part -> part.cost() instanceof SacrificePermanentCost sacrifice
                        && sacrifice.trackSacrificedManaValue())
                .flatMap(part -> part.objects().permanentIds().stream())
                .map(id -> gameQueryService.findPermanentById(gameData, id)).filter(Objects::nonNull)
                .map(sacrificed -> gameQueryService.getPermanentManaValue(gameData, sacrificed))
                .findFirst().orElse(choices.effectiveXValue());
    }

    /**
     * The spell's "distribute N counters among any number of target creatures" effect, whose
     * per-target amounts the controller announces onto {@code StackEntry.damageAssignments}.
     */
    DistributeCountersAmongTargetsEffect findChosenCounterDistribution(List<CardEffect> effects) {
        for (CardEffect e : effects) {
            if (e instanceof DistributeCountersAmongTargetsEffect d && d.mode() == DivisionMode.CHOSEN) {
                return d;
            }
        }
        return null;
    }

    private void validateDividedPreventionAssignments(GameData gameData, Card card, UUID playerId,
                                                       Map<UUID, Integer> damageAssignments,
                                                       PreventDividedDamageEffect preventDivided) {
        int expectedPrevention = amountEvaluationService.evaluate(gameData,
                preventDivided.amount(),
                com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(playerId));
        int totalPrevention = damageAssignments.values().stream().mapToInt(Integer::intValue).sum();
        if (!damageAssignments.isEmpty() && totalPrevention != expectedPrevention) {
            throw new IllegalStateException("Prevention assignments must sum to " + expectedPrevention);
        }
        if (damageAssignments.size() > expectedPrevention) {
            throw new IllegalStateException("Too many targets");
        }
        GameActionException.throwIfPresent(targetLegalityService.checkFlagbearerTargetChoiceForDividedAssignments(
                gameData, card, List.of(preventDivided), damageAssignments.keySet(), playerId));
        PermanentPredicate assignmentRestriction = preventDivided.targetSpec().targetPredicate()
                .permanentRestriction().orElseThrow();
        FilterContext assignmentContext = new FilterContext(gameData, card.getId(), playerId, null, null);
        TargetSource source = targetabilityService.spell(gameData, card, playerId, List.of(preventDivided), null);
        for (Map.Entry<UUID, Integer> assignment : damageAssignments.entrySet()) {
            if (!gameData.playerIds.contains(assignment.getKey())) {
                Permanent target = gameQueryService.findPermanentById(gameData, assignment.getKey());
                if (target == null) {
                    throw new IllegalStateException("Invalid target");
                }
                if (!predicateEvaluationService.matchesPermanentPredicate(
                        target, assignmentRestriction, assignmentContext)) {
                    throw new IllegalStateException("Target must be a creature, planeswalker, battle, or player");
                }
                targetabilityService.reason(gameData, target, source)
                        .ifPresent(reason -> { throw new GameActionException(reason); });
            } else {
                targetabilityService.playerReason(gameData, assignment.getKey(), source)
                        .ifPresent(reason -> { throw new GameActionException(reason); });
            }
            if (assignment.getValue() <= 0) {
                throw new IllegalStateException("Each prevention assignment must be positive");
            }
        }
    }

    DealDividedDamageEffect findChosenDividedDamageEffect(List<CardEffect> effects) {
        for (CardEffect e : effects) {
            if (e instanceof DealDividedDamageEffect d
                    && d.mode() == DivisionMode.CHOSEN && !d.etbAssignments()) {
                return d;
            }
            if (e instanceof ConditionalEffect conditional) {
                DealDividedDamageEffect nested =
                        findChosenDividedDamageEffect(List.of(conditional.wrapped()));
                if (nested != null) {
                    return nested;
                }
            }
            if (e instanceof ConditionalReplacementEffect conditional) {
                if (conditional.baseEffect() != null) {
                    DealDividedDamageEffect nested =
                            findChosenDividedDamageEffect(List.of(conditional.baseEffect()));
                    if (nested != null) {
                        return nested;
                    }
                }
                if (conditional.upgradedEffect() != null) {
                    DealDividedDamageEffect nested =
                            findChosenDividedDamageEffect(List.of(conditional.upgradedEffect()));
                    if (nested != null) {
                        return nested;
                    }
                }
            }
        }
        return null;
    }

    private DealDividedDamageEffect findChosenDividedDamageEffectForCast(
            GameData gameData, UUID playerId, List<CardEffect> effects, int xValue, boolean kicked) {
        for (CardEffect e : effects) {
            if (e instanceof DealDividedDamageEffect d
                    && d.mode() == DivisionMode.CHOSEN && !d.etbAssignments()) {
                return d;
            }
            if (e instanceof ConditionalEffect conditional) {
                DealDividedDamageEffect nested = findChosenDividedDamageEffectForCast(
                        gameData, playerId, List.of(conditional.wrapped()), xValue, kicked);
                if (nested != null) {
                    return nested;
                }
            }
            if (e instanceof ConditionalReplacementEffect conditional) {
                CardEffect selected = conditionEvaluationService.isMet(
                        gameData, conditional.condition(),
                        com.github.laxika.magicalvibes.service.effect.ConditionContext
                                .forCasting(playerId, kicked, false).withXValue(xValue))
                        ? conditional.upgradedEffect() : conditional.baseEffect();
                if (selected != null) {
                    DealDividedDamageEffect nested = findChosenDividedDamageEffectForCast(
                            gameData, playerId, List.of(selected), xValue, kicked);
                    if (nested != null) {
                        return nested;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Whether {@code playerId}'s cast being made is a resolution cast for its card's madness cost (CR 702.35a), which
     * an amount it divides may read (Avacyn's Judgment).
     */
    static boolean castForMadnessCost(GameData gameData, UUID playerId) {
        CastSource source = gameData.castSourceOf(playerId);
        return source.resolution() != null && source.resolution().castForMadness();
    }

    private void validateDividedDamageTargetability(GameData gameData, Card card, UUID playerId,
                                                     Map<UUID, Integer> assignments,
                                                     DealDividedDamageEffect dividedEffect) {
        TargetSource source = targetabilityService.spell(gameData, card, playerId, List.of(dividedEffect), null);
        for (UUID assignedTargetId : assignments.keySet()) {
            if (gameData.playerIds.contains(assignedTargetId)) {
                GameActionException.throwIfPresent(
                        targetLegalityService.checkSpellPlayerTarget(gameData, assignedTargetId, playerId, card,
                        new com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter(
                                new com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate(
                                        com.github.laxika.magicalvibes.model.filter.PlayerRelation.ANY),
                                "Target must be a player")));
            }
            Permanent target = gameQueryService.findPermanentById(gameData, assignedTargetId);
            if (target != null) {
                targetabilityService.reason(gameData, target, source)
                        .ifPresent(reason -> { throw new GameActionException(reason); });
            }
        }
    }

    private boolean isValidDividedDamagePermanentTarget(GameData gameData, Permanent target,
                                                        DealDividedDamageEffect dividedEffect) {
        return gameQueryService.isCreature(gameData, target)
                || (dividedEffect.canTargetPlaneswalkers()
                || dividedEffect.canTargetPlayers()) && gameQueryService.isPlaneswalker(gameData, target)
                || dividedEffect.canTargetPlayers() && gameQueryService.isBattle(gameData, target);
    }

    DealDividedDamageEffect findKickedDividedDamageEffect(List<CardEffect> effects) {
        for (CardEffect e : effects) {
            if (e instanceof ConditionalReplacementEffect kre && kre.condition() instanceof Kicked
                    && kre.upgradedEffect() instanceof DealDividedDamageEffect ddae) {
                return ddae;
            }
        }
        return null;
    }
}
