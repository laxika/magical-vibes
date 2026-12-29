package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.effect.LinkedCopyScope;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Checks the targets of effects. The structural part of every effect's targeting is its {@link TargetSpec}
 * ({@code CardEffect.targetSpec()}), which this service interprets first for every effect. A method annotated
 * {@link ValidatesTarget} for the effect's class, when one is registered, runs after it and holds only the rules a
 * spec cannot express (an opponent relation, a controller or owner comparison, a chosen source, tolerance of a
 * missing target); such an effect still declares its spec.
 *
 * <p>It interprets the spec itself instead of asking {@code TargetPredicateEvaluationService}, since injecting that
 * service here would close a constructor cycle; {@code TargetPredicateEquivalenceTest} holds the two to the same answers.
 */
@Service
public class TargetValidationService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetValidatorRegistry registry;

    public TargetValidationService(GameQueryService gameQueryService,
                                   PredicateEvaluationService predicateEvaluationService,
                                   TargetValidatorRegistry registry) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.registry = registry;
    }

    public Optional<GameText> checkEffectTargets(List<CardEffect> effects, TargetValidationContext context) {
        return checkEffectTargets(effects, context, false);
    }

    public Optional<GameText> checkEffectTargets(List<CardEffect> effects, TargetValidationContext context,
                                               boolean teamworkCostPaid) {
        for (CardEffect effect : effects) {
            CardEffect effectToValidate = unwrapTargetingEffect(effect, teamworkCostPaid);
            // The declarative TargetSpec interpreter runs FIRST for every context (it lives in the
            // service, not as a scanned @ValidatesTarget bean, so contexts that build the registry
            // outside Spring still get it). A registered class validator, when present, runs after
            // it as the escape hatch for logic the spec cannot express.
            TargetSpec spec = effectToValidate.targetSpec();
            TargetValidator validator = registry.getValidator(effectToValidate);
            boolean spellTargetPath = context.targetZone() == Zone.STACK
                    && EffectResolution.targetsSpellOnStack(effectToValidate);
            Optional<GameText> refusal = Optional.empty();
            if (spec.targetPredicate() != null && !spellTargetPath) {
                refusal = checkSpec(context, spec, effectToValidate);
            }
            if (refusal.isEmpty() && validator != null) {
                refusal = validator.validate(context, effectToValidate);
            }
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    /**
     * Conditional and optional wrappers preserve the wrapped effect's target specification, but cast-time
     * rules such as an optional graveyard target also need the concrete effect's extra targeting
     * flags (for example {@code ReturnCardFromGraveyardEffect.upTo()}).
     */
    private static CardEffect unwrapTargetingEffect(CardEffect effect, boolean teamworkCostPaid) {
        CardEffect unwrapped = effect;
        while (true) {
            if (unwrapped instanceof ConditionalEffect conditional) {
                unwrapped = conditional.wrapped();
            } else if (unwrapped instanceof MayEffect may && may.wrapped().targetSpec() != TargetSpec.NONE) {
                unwrapped = may.wrapped();
            } else if (unwrapped instanceof ConditionalReplacementEffect replacement) {
                unwrapped = replacement.condition() instanceof TeamworkCostPaid
                        ? (teamworkCostPaid ? replacement.upgradedEffect() : replacement.baseEffect())
                        : replacement.baseEffect();
            } else {
                return unwrapped;
            }
        }
    }

    /**
     * Interprets a declarative {@link TargetSpec} into the same structural target checks the
     * hand-written {@code @ValidatesTarget} validators perform. Called only when the spec targets
     * something. Semantics mirror the corresponding validators exactly (see
     * {@code DamageTargetValidators} / {@code DestructionTargetValidators}).
     *
     * <p>Everything about <em>which</em> permanent is legal comes from the spec's
     * {@link TargetSpec#targetPredicate()}: the declared target's own restriction and the narrowing
     * predicate are one composed {@code PermanentPredicate} there, evaluated by the service that
     * owns that hierarchy. Two consequences, both rules-correct and both deliberate (CR 613.1d,
     * layer 4 — type-changing effects are applied before targeting legality is judged): "target
     * land" now accepts a permanent a type-<em>replacing</em> effect turned into a land, and "any
     * target" now rejects a planeswalker that stopped being one.</p>
     *
     * <p>The zone-wide graveyard gate (Ground Seal) stays here rather than in the predicate: it is
     * a property of the board, not of the candidate. So is the CR 702.16b protection check, which
     * runs for every permanent target whatever {@link TargetSpec#harmful()} says: protection stops
     * a beneficial target as well.</p>
     */
    /** The permanent the choosing ability's source is or last was: as the context names it, else by its card. */
    private static UUID sourcePermanentId(TargetValidationContext ctx) {
        if (ctx.sourcePermanentId() != null) {
            return ctx.sourcePermanentId();
        }
        if (ctx.sourcePermanentSnapshot() != null) {
            return ctx.sourcePermanentSnapshot().getId();
        }
        Card source = ctx.sourceCard();
        if (source == null) {
            return null;
        }
        for (UUID playerId : ctx.gameData().orderedPlayerIds) {
            for (Permanent permanent : ctx.gameData().playerBattlefields.getOrDefault(playerId, java.util.List.of())) {
                if (permanent.getCard().getId().equals(source.getId())
                        || permanent.getOriginalCard().getId().equals(source.getId())) {
                    return permanent.getId();
                }
            }
        }
        return null;
    }

    private Optional<GameText> checkSpec(TargetValidationContext ctx, TargetSpec spec, CardEffect effect) {
        TargetPredicate predicate = spec.targetPredicate();

        boolean graveyardTarget = predicate.admits(TargetPredicate.Kind.GRAVEYARD_CARD)
                && ctx.targetZone() == Zone.GRAVEYARD;
        boolean omittedOptionalGraveyardTarget = ctx.targetId() == null
                && effect instanceof ReturnCardFromGraveyardEffect returnEffect && returnEffect.upTo();
        if (omittedOptionalGraveyardTarget) {
            return Optional.empty();
        }
        if (graveyardTarget
                && !gameQueryService.canGraveyardCardsBeTargeted(ctx.gameData())) {
            return Optional.of(GameText.plain("Cards in graveyards can't be the targets of spells or abilities"));
        }
        if (graveyardTarget) {
            return checkGraveyardTarget(ctx, predicate);
        }

        boolean exiledCardTarget = predicate.admits(TargetPredicate.Kind.EXILED_CARD)
                && ctx.targetZone() == Zone.EXILE;
        if (exiledCardTarget) {
            Optional<GameText> refusal = checkTargetChosen(ctx);
            if (refusal.isPresent()) {
                return refusal;
            }
            var exiled = ctx.gameData().findExiledCard(ctx.targetId());
            if (exiled == null || exiled.faceDown()) {
                return Optional.of(GameText.plain("Target card not found in exile"));
            }
            TargetPredicate.ExiledCards restriction = (TargetPredicate.ExiledCards)
                    predicate.leaf(TargetPredicate.Kind.EXILED_CARD).orElseThrow();
            if (!restriction.inAnte() && ctx.gameData().antedCardIds.contains(ctx.targetId())) {
                return Optional.of(GameText.plain("Target card not found in exile"));
            }
            if (restriction.exiledWithSource()) {
                UUID sourceId = sourcePermanentId(ctx);
                if (sourceId == null || !exiled.exiledWithUnderScope(sourceId,
                        LinkedCopyScope.readingScope(restriction.linkedScope(), ctx.sourceCard()))
                        || restriction.abilityLink() != null
                        && !restriction.abilityLink().equals(exiled.abilityLink())) {
                    return Optional.of(GameText.plain("Target card is not exiled with this permanent"));
                }
            }
            boolean ownCard = Objects.equals(exiled.ownerId(), ctx.sourceControllerId());
            if (restriction.owner() == com.github.laxika.magicalvibes.model.filter.PlayerRelation.SELF && !ownCard
                    || restriction.owner() == com.github.laxika.magicalvibes.model.filter.PlayerRelation.OPPONENT && ownCard) {
                return Optional.of(GameText.plain("Target card doesn't have the required owner"));
            }
            UUID sourceCardId = ctx.sourceCard() == null ? null : ctx.sourceCard().getId();
            CardPredicate bound = PredicateEvaluationService.bindCardsThisWay(
                    PredicateEvaluationService.bindTriggeringPlayerOwner(restriction.inner(), ctx.triggeringPlayerId(),
                            exiled.ownerId()), ctx.gameData(), ctx.stepResults(), exiled.card().getId());
            if (!predicateEvaluationService.matchesCardPredicate(exiled.card(), bound, sourceCardId, ctx.gameData(),
                    exiled.ownerId(), ctx.sourcePermanentId(), ctx.sourcePowerAtTrigger(), ctx.xValue(),
                    ctx.sourcePermanentSnapshot(), null, ctx.gainLink())) {
                return Optional.of(GameText.plain("Target card does not match the required predicate ("
                        + CardPredicateUtils.describeFilter(restriction.inner()) + ")"));
            }
            return Optional.empty();
        }

        boolean handCardTarget = predicate.admits(TargetPredicate.Kind.HAND_CARD);
        if (handCardTarget) {
            Optional<GameText> refusal = checkTargetChosen(ctx);
            if (refusal.isPresent()) {
                return refusal;
            }
            UUID controllerId = ctx.sourceControllerId();
            Card target = controllerId == null ? null : gameDataHandCard(ctx, controllerId, ctx.targetId());
            if (target != null) {
                TargetPredicate.HandCards restriction = (TargetPredicate.HandCards)
                        predicate.leaf(TargetPredicate.Kind.HAND_CARD).orElseThrow();
                UUID sourceCardId = ctx.sourceCard() == null ? null : ctx.sourceCard().getId();
                if (!predicateEvaluationService.matchesCardPredicate(
                        target, restriction.inner(), sourceCardId, ctx.gameData(), controllerId,
                        ctx.sourcePermanentId(), ctx.sourcePowerAtTrigger(), ctx.xValue(),
                        ctx.sourcePermanentSnapshot(), null, ctx.gainLink())) {
                    return Optional.of(GameText.plain("Target card does not match the required predicate"));
                }
                if (!predicate.admits(TargetPredicate.Kind.PERMANENT)
                        && !predicate.admits(TargetPredicate.Kind.PLAYER)) {
                    return Optional.empty();
                }
            } else if (!predicate.admits(TargetPredicate.Kind.PERMANENT)
                    && !predicate.admits(TargetPredicate.Kind.PLAYER)) {
                return Optional.of(GameText.plain("Target card is not in its controller's hand"));
            }
        }

        PermanentPredicate restriction = predicate.permanentRestriction().orElse(null);
        if (restriction != null && demandsPermanentTarget(predicate, restriction, effect)) {
            Optional<GameText> refusal = checkTargetChosen(ctx);
            if (refusal.isPresent()) {
                return refusal;
            }
            boolean playerTarget = predicate.admits(TargetPredicate.Kind.PLAYER)
                    && ctx.gameData().playerIds.contains(ctx.targetId());
            if (!playerTarget) {
                refusal = checkBattlefieldTarget(ctx);
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
        }

        Permanent target = findBattlefieldTarget(ctx);
        if (target == null) {
            return Optional.empty();
        }
        if (!predicate.admits(TargetPredicate.Kind.PERMANENT)) {
            return Optional.of(GameText.plain("Target must be a player"));
        }
        if (restriction != null) {
            FilterContext filterContext = sourceFilterContext(ctx);
            if (!predicateEvaluationService.matchesPermanentPredicate(target, restriction, filterContext)) {
                return Optional.of(GameText.plain(rejectionMessage(predicate, restriction, target, filterContext)));
            }
        }
        return Optional.empty();
    }

    private Card gameDataHandCard(TargetValidationContext ctx, UUID controllerId, UUID targetId) {
        return ctx.gameData().playerHands.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> card.getId().equals(targetId))
                .findFirst()
                .orElse(null);
    }

    private Optional<GameText> checkGraveyardTarget(TargetValidationContext ctx, TargetPredicate predicate) {
        Optional<GameText> refusal = checkTargetChosen(ctx);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (ctx.targetZone() != Zone.GRAVEYARD) {
            return Optional.of(GameText.plain("Ability requires a graveyard target"));
        }
        Card target = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
        if (target == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        UUID controllerId = ctx.sourceControllerId() != null
                ? ctx.sourceControllerId() : findSourcePermanentController(ctx);
        if (gameQueryService.isLandCardTargetRestricted(ctx.gameData(), target, controllerId)) {
            return Optional.of(GameText.plain(
                    "Land cards in graveyards can't be the targets of spells or abilities opponents control"));
        }

        TargetPredicate.GraveyardCards restriction = (TargetPredicate.GraveyardCards)
                predicate.leaf(TargetPredicate.Kind.GRAVEYARD_CARD).orElseThrow();
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(
                ctx.gameData(), ctx.targetId());
        if (restriction.scope() == GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD && ctx.triggeringPlayerId() != null
                && !ctx.triggeringPlayerId().equals(graveyardOwnerId)) {
            return Optional.of(GameText.plain("Target card is not in that player's graveyard"));
        }
        if (controllerId != null && graveyardOwnerId != null
                && !restriction.scope().graveyardOwners(
                        ctx.gameData().orderedPlayerIds, controllerId).contains(graveyardOwnerId)) {
            return Optional.of(GameText.plain("Target card is not in an allowed graveyard"
                    + (restriction.scope() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD
                    ? " (your graveyard only)" : "")));
        }
        UUID sourceCardId = ctx.sourceCard() == null ? null : ctx.sourceCard().getId();
        if (ctx.sourceCard() != null && ctx.sourceCard().getTargetGroups().size() == 1
                && ctx.sourceCard().getTargetFilter() instanceof GraveyardCardPredicateTargetFilter filter
                && !predicateEvaluationService.matchesCardPredicate(target, filter.predicate(),
                sourceCardId, ctx.gameData(), graveyardOwnerId, ctx.sourcePermanentId(),
                ctx.sourcePowerAtTrigger(), ctx.xValue(), ctx.sourcePermanentSnapshot(), ctx.eventValue(),
                ctx.gainLink())) {
            return Optional.of(GameText.plain("Target card no longer matches the required predicate"));
        }
        if (!predicateEvaluationService.matchesCardPredicate(
                target, restriction.inner(), sourceCardId, ctx.gameData(), graveyardOwnerId,
                ctx.sourcePermanentId(), ctx.sourcePowerAtTrigger(), ctx.xValue(), ctx.sourcePermanentSnapshot(),
                ctx.eventValue(), ctx.gainLink())) {
            String description = CardPredicateUtils.describeFilter(restriction.inner());
            return Optional.of(GameText.plain(description.equals("card")
                    ? "Target card does not match the required predicate"
                    : "Target card must be a " + description));
        }
        return Optional.empty();
    }

    /**
     * Whether the spec insists that a target be supplied at all. Two shapes say no:
     *
     * <ul>
     *   <li>An effect that distributes an announced amount among its targets (CR 601.2d) keeps them
     *       in {@code StackEntry.damageAssignments}, so the {@code targetId} handed to validation is
     *       null by design and the caller — not the predicate — decides whether that is legal. This
     *       used to be bought by declaring {@code PLAYER_OR_PERMANENT}, a category the interpreter
     *       no-ops on, which hid what the effect really targets.</li>
     *   <li>A predicate that accepts every player <em>and</em> every permanent restricts nothing, so
     *       there is nothing for it to demand.</li>
     * </ul>
     *
     * <p>Every other shape either narrows the domain ("a permanent, not a player") or narrows within
     * it, and can only judge a target that exists.</p>
     */
    private static boolean demandsPermanentTarget(TargetPredicate predicate, PermanentPredicate restriction,
                                                  CardEffect effect) {
        if (EffectResolution.distributesAmountsAmongTargets(effect)) {
            return false;
        }
        return !predicate.admits(TargetPredicate.Kind.PLAYER)
                || !(restriction instanceof PermanentTruePredicate);
    }

    /**
     * Why {@code target} is not legal under {@code restriction}. A conjunction blames the first
     * component that actually failed, so "target artifact creature" still reports "must be a
     * creature" for a land while a bespoke narrowing keeps the generic wording.
     */
    private String rejectionMessage(TargetPredicate predicate, PermanentPredicate restriction,
                                    Permanent target, FilterContext filterContext) {
        if (restriction instanceof PermanentAllOfPredicate allOf) {
            for (PermanentPredicate part : allOf.predicates()) {
                if (!predicateEvaluationService.matchesPermanentPredicate(target, part, filterContext)) {
                    return rejectionMessage(predicate, part, target, filterContext);
                }
            }
        }
        List<String> kinds = new ArrayList<>(describe(restriction));
        if (kinds.isEmpty()) {
            return "Target does not match the required predicate";
        }
        if (predicate.admits(TargetPredicate.Kind.PLAYER)) {
            kinds.add("player");
        }
        return "Target must be a " + joinKinds(kinds);
    }

    /**
     * The nouns {@code restriction} accepts, or empty when it has no natural phrasing — a
     * disjunction only phrases when every branch does, otherwise the sentence would understate
     * what is legal.
     */
    private static List<String> describe(PermanentPredicate restriction) {
        return switch (restriction) {
            case PermanentIsCreaturePredicate ignored -> List.of("creature");
            case PermanentIsLandPredicate ignored -> List.of("land");
            case PermanentIsPlaneswalkerPredicate ignored -> List.of("planeswalker");
            case PermanentIsBattlePredicate ignored -> List.of("battle");
            case PermanentAnyOfPredicate anyOf -> {
                List<String> kinds = new ArrayList<>();
                for (PermanentPredicate branch : anyOf.predicates()) {
                    List<String> branchKinds = describe(branch);
                    if (branchKinds.isEmpty()) {
                        yield List.of();
                    }
                    kinds.addAll(branchKinds);
                }
                yield List.copyOf(kinds);
            }
            default -> List.of();
        };
    }

    private static String joinKinds(List<String> kinds) {
        if (kinds.size() == 1) {
            return kinds.getFirst();
        }
        if (kinds.size() == 2) {
            return kinds.getFirst() + " or " + kinds.getLast();
        }
        return String.join(", ", kinds.subList(0, kinds.size() - 1)) + ", or " + kinds.getLast();
    }

    /**
     * The context a spec's narrowing predicate is evaluated in. Source-relative predicates
     * ("target creature blocking or blocked by this creature", "another creature you control")
     * resolve nothing without the source, so the ability's source card and — when the source is a
     * permanent — its controller must travel with the predicate.
     */
    private FilterContext sourceFilterContext(TargetValidationContext ctx) {
        FilterContext filterContext = FilterContext.of(ctx.gameData());
        if (ctx.sourceCard() != null) {
            filterContext = filterContext.withSourceCardId(ctx.sourceCard().getId());
            UUID controllerId = ctx.sourceControllerId() != null
                    ? ctx.sourceControllerId() : findSourcePermanentController(ctx);
            if (controllerId != null) {
                filterContext = filterContext.withSourceControllerId(controllerId);
            }
            if (ctx.sourcePermanentSnapshot() != null) {
                filterContext = filterContext.withSourcePermanentSnapshot(ctx.sourcePermanentSnapshot());
            }
        }
        if (ctx.defendingPlayerId() != null) {
            filterContext = filterContext.withDefendingPlayerId(ctx.defendingPlayerId());
        }
        if (ctx.triggeringPermanentId() != null) {
            filterContext = filterContext.withTriggeringPermanentId(ctx.triggeringPermanentId());
        }
        if (ctx.triggeringPlayerId() != null) {
            filterContext = filterContext.withTriggeringPlayerId(ctx.triggeringPlayerId());
        }
        return filterContext.withXValue(ctx.xValue()).withEventValue(ctx.eventValue()).withGainLink(ctx.gainLink());
    }

    public Optional<GameText> checkTargetChosen(TargetValidationContext ctx) {
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Ability requires a target"));
        }
        return Optional.empty();
    }

    /** The chosen target as a permanent on the battlefield, or {@code null} when it is none. */
    public Permanent findBattlefieldTarget(TargetValidationContext ctx) {
        return ctx.targetId() == null ? null : gameQueryService.findPermanentById(ctx.gameData(), ctx.targetId());
    }

    public Optional<GameText> checkBattlefieldTarget(TargetValidationContext ctx) {
        Optional<GameText> refusal = checkTargetChosen(ctx);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (findBattlefieldTarget(ctx) == null) {
            return Optional.of(GameText.plain("Invalid target permanent"));
        }
        return Optional.empty();
    }

    public Optional<GameText> checkCreatureTarget(TargetValidationContext ctx) {
        Optional<GameText> refusal = checkBattlefieldTarget(ctx);
        if (refusal.isEmpty() && !gameQueryService.isCreature(ctx.gameData(), findBattlefieldTarget(ctx))) {
            return Optional.of(GameText.plain("Target must be a creature"));
        }
        return refusal;
    }

    public Optional<GameText> checkTargetPlayer(TargetValidationContext ctx) {
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Ability requires a target player"));
        }
        if (!ctx.gameData().playerIds.contains(ctx.targetId())) {
            return Optional.of(GameText.plain("Target must be a player"));
        }
        return Optional.empty();
    }

    public UUID findSourcePermanentId(TargetValidationContext ctx) {
        for (UUID playerId : ctx.gameData().orderedPlayerIds) {
            List<Permanent> battlefield = ctx.gameData().playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (p.getCard() == ctx.sourceCard()) {
                    return p.getId();
                }
            }
        }
        return null;
    }

    public UUID findSourcePermanentController(TargetValidationContext ctx) {
        if (ctx.sourceControllerId() != null) {
            return ctx.sourceControllerId();
        }
        for (UUID playerId : ctx.gameData().orderedPlayerIds) {
            List<Permanent> battlefield = ctx.gameData().playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (p.getCard() == ctx.sourceCard()) {
                    return playerId;
                }
            }
        }
        return null;
    }
}
