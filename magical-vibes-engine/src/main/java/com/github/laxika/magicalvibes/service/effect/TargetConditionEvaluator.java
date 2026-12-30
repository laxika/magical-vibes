package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaSpentOnCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.condition.GiantWizardOrSpellDealtDamageToTargetThisTurn;
import com.github.laxika.magicalvibes.model.condition.TargetCondition;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardManaValueAtLeast;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardManaValueAtMost;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardManaValueEqualsStepAmount;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardMatches;
import com.github.laxika.magicalvibes.model.condition.TargetManaValueAtMostControllerGraveyardCount;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentAttackedTargetMatches;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentManaValueAtMostColorsSpent;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentManaValueEqualsControllerUnspentMana;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerAttackedBySubtypeControllerControlledThisTurn;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerAttackedControllerDuringLastTurn;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerCouldCastSorcery;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIs;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsAfraidOfController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsChosenPlayer;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsController;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerMatches;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerTurn;
import com.github.laxika.magicalvibes.model.condition.TargetSpellCanBeCountered;
import com.github.laxika.magicalvibes.model.condition.TargetSpellManaSpentLessThanManaValue;
import com.github.laxika.magicalvibes.model.condition.TargetSpellManaValueAtMostGreatestControlledPermanentManaValue;
import com.github.laxika.magicalvibes.model.condition.TargetSpellMatches;
import com.github.laxika.magicalvibes.model.condition.TargetSpellNoManaSpentToCast;
import com.github.laxika.magicalvibes.model.condition.TargetSpellSharesColorWithControlledCreature;
import com.github.laxika.magicalvibes.model.condition.TargetSpellWouldDestroyLandYouControl;
import com.github.laxika.magicalvibes.model.condition.TargetToughnessAtMostControllerGraveyardCount;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerDestroysPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RemovalEffect;
import com.github.laxika.magicalvibes.model.effect.RemovalKind;
import com.github.laxika.magicalvibes.model.effect.RemoveDamageFromTargetLandInsteadOfNextDestructionEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link TargetCondition}, a condition about the target of a spell or ability. */
@RequiredArgsConstructor
final class TargetConditionEvaluator {

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;

    boolean isMet(GameData gameData, TargetCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case GiantWizardOrSpellDealtDamageToTargetThisTurn ignored ->
                    ctx.controllerId() != null
                            && ctx.targetId() != null
                            && DamageHistory.any(gameData.turnHistory(), DamageHistory.toPermanent(ctx.targetId())
                            .and(DamageHistory.byController(ctx.controllerId()))
                            .and(damage -> damage.source().spell() || DamageHistory.bySubtype(CardSubtype.GIANT)
                                    .or(DamageHistory.bySubtype(CardSubtype.WIZARD)).test(damage)));
            case TargetPlayerAttackedBySubtypeControllerControlledThisTurn c -> {
                UUID thatPlayerId = conditions.thatPlayer(gameData, ctx);
                yield thatPlayerId != null && ctx.controllerId() != null
                        && gameQueryService.wasPlayerAttackedByControlledSubtypeThisTurn(
                        gameData, thatPlayerId, ctx.controllerId(), c.subtype());
            }
            case TargetPlayerAttackedControllerDuringLastTurn ignored ->
                ctx.targetId() != null
                        && ctx.controllerId() != null
                        && ConditionEvaluationService.attackedDuringLastTurn(gameData,
                                gameData.playerIds.contains(ctx.targetId())
                                ? ctx.targetId()
                                : gameQueryService.findPermanentController(gameData, ctx.targetId()),
                                ctx.controllerId());
            case TargetPlayerIsAfraidOfController ignored ->
                    targetPlayerIsAfraidOfController(gameData, ctx);
            case TargetPlayerTurn ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(gameData.activePlayerId);
            case TargetPlayerMatches c -> {
                UUID judgedPlayerId = judgedPlayer(gameData, ctx);
                yield judgedPlayerId != null && targetLegalityService.matchesPlayerPredicate(
                        gameData, ctx.controllerId(), judgedPlayerId, c.predicate(), ctx.sourcePermanentId(), null,
                        ctx.gainLink());
            }
            case TargetPlayerCouldCastSorcery ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(gameData.activePlayerId)
                            && (gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                            || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN)
                            && gameData.stack.isEmpty();
            case TargetPlayerIsController ignored ->
                    ctx.targetId() != null && ctx.targetId().equals(ctx.controllerId());
            case TargetPlayerIs c -> c.playerId() != null && c.playerId().equals(ctx.targetId());
            case TargetPlayerIsChosenPlayer ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield ctx.targetId() != null && source != null
                        && ConditionEvaluationService.sourceChoices(source, ctx).players().contains(ctx.targetId());
            }
            case TargetPermanentAttackedTargetMatches c -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                Permanent attackedTarget = target == null || target.getAttackTarget() == null
                        ? null : gameQueryService.findPermanentById(gameData, target.getAttackTarget());
                yield attackedTarget != null && conditions.matchesPermanent(gameData, attackedTarget, c.filter(), ctx);
            }
            case TargetManaValueAtMostControllerGraveyardCount ignored ->
                    targetManaValueAtMostControllerGraveyardCount(gameData, ctx);
            case TargetGraveyardCardManaValueAtMost c ->
                    targetGraveyardCardManaValueAtMost(gameData, ctx, c.maxManaValue());
            case TargetGraveyardCardManaValueAtLeast c ->
                    targetGraveyardCardManaValueAtLeast(gameData, ctx, c.minManaValue());
            case TargetGraveyardCardMatches c -> targetGraveyardCardMatches(gameData, ctx, c);
            case TargetGraveyardCardManaValueEqualsStepAmount c ->
                    targetGraveyardCardManaValueEqualsStepAmount(gameData, ctx, c.kind());
            case TargetPermanentMatches c -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                if (target == null && ctx.targetId() != null) {
                    // Last known information: "if it was a token" after the target already left (CR 608.2h).
                    target = ConditionEvaluationService.lastKnownPermanent(gameData, ctx.targetId());
                    if (target != null && target.getLastKnownCard() == null
                            && c.filter() instanceof PermanentHasSupertypePredicate supertypePredicate
                            && target.getLastKnownSupertypes() != null) {
                        yield target.getLastKnownSupertypes().contains(supertypePredicate.supertype());
                    }
                }
                yield target != null && conditions.matchesPermanent(gameData, target, c.filter(), ctx);
            }
            case TargetPermanentManaValueEqualsControllerUnspentMana ignored -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                var manaPool = ctx.controllerId() == null
                        ? null
                        : gameData.playerManaPools.get(ctx.controllerId());
                yield target != null && manaPool != null
                        && gameQueryService.getPermanentManaValue(gameData, target) == manaPool.getTotalAllMana();
            }
            case TargetPermanentManaValueAtMostColorsSpent ignored -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                yield target != null
                        && gameQueryService.getPermanentManaValue(gameData, target)
                        <= manaSpentOnCast(gameData, ctx).colorCount();
            }
            case TargetToughnessAtMostControllerGraveyardCount ignored ->
                    targetToughnessAtMostControllerGraveyardCount(gameData, ctx);
            case TargetSpellCanBeCountered ignored -> {
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = ctx.targetId() == null ? null
                        : gameData.stack.stream()
                                .filter(se -> se.isIdentifiedBy(ctx.targetId()))
                                .findFirst().orElse(null);
                yield targetSpell != null
                        && !gameQueryService.isUncounterable(gameData, targetSpell.getCard())
                        && !(ctx.sourceCard() != null && gameQueryService.isProtectedFromCounterBySourceCard(
                                gameData, targetSpell.getControllerId(), ctx.sourceCard()))
                        && !gameQueryService.controlsCounterExileReplacement(gameData, ctx.controllerId());
            }
            case TargetSpellManaSpentLessThanManaValue ignored -> {
                if (ctx.targetId() == null) {
                    yield false;
                }
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = gameData.stack.stream()
                        .filter(se -> se.isIdentifiedBy(ctx.targetId()))
                        .findFirst().orElse(null);
                if (targetSpell != null) {
                    yield targetSpell.getManaSpentToCast() < gameData.spellManaValueOf(targetSpell);
                }
                GameData.CounteredSpellManaCost countered = gameData.counteredSpellManaCosts.get(ctx.targetId());
                yield countered != null && countered.manaSpent() < countered.manaValue();
            }
            case TargetSpellManaValueAtMostGreatestControlledPermanentManaValue ignored ->
                    targetSpellManaValueAtMostGreatestControlledPermanentManaValue(gameData, ctx);
            case TargetSpellMatches c -> {
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = ctx.targetId() == null ? null
                        : gameData.stack.stream()
                                .filter(se -> se.isIdentifiedBy(ctx.targetId()))
                                .findFirst().orElse(null);
                if (targetSpell == null) {
                    // A spell countered earlier in this resolution is judged by the card it left behind, as
                    // "counter target spell. If it was ..." reads it after the counter has removed it.
                    Card lastKnown = ctx.targetId() == null ? null
                            : gameQueryService.findCardById(gameData, ctx.targetId());
                    GameData.CounteredSpellManaCost countered = ctx.targetId() == null ? null
                            : gameData.counteredSpellManaCosts.get(ctx.targetId());
                    if ((lastKnown != null || countered != null)
                            && c.filter() instanceof com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate maxValue) {
                        // Its mana value as it last was on the stack: X as chosen, 0 for a face-down one, which is
                        // known by its stack id alone (CR 608.2h).
                        int manaValue = countered != null ? countered.manaValue() : gameData.manaValueOf(lastKnown);
                        yield manaValue <= maxValue.maxManaValue();
                    }
                    if (lastKnown == null || !(c.filter() instanceof StackEntrySubtypeInPredicate subtypeIn)) {
                        yield false;
                    }
                    yield lastKnown.getSubtypes().stream().anyMatch(subtypeIn.subtypes()::contains);
                }
                if (c.filter() instanceof com.github.laxika.magicalvibes.model.filter.StackEntrySharesNameWithCardExiledWithSourcePredicate) {
                    // A card paid from exile is no longer linked to its source; the cost snapshot survives it.
                    yield ctx.triggeringCard() != null
                            && CardNames.share(ctx.triggeringCard(),
                                    CastingPermissionService.spellAsEffectsSeeIt(targetSpell).getCard());
                }
                yield predicateEvaluationService.matchesStackEntryPredicate(gameData, targetSpell, c.filter(),
                        ctx.controllerId(), ctx.sourcePermanent(), ctx.xValue(), ctx.gainLink());
            }
            case TargetSpellNoManaSpentToCast ignored -> {
                com.github.laxika.magicalvibes.model.StackEntry targetSpell = gameQueryService
                        .findStackEntryByCardId(gameData, ctx.targetId());
                yield targetSpell != null && targetSpell.getManaSpentToCast() == 0;
            }
            case TargetSpellWouldDestroyLandYouControl ignored ->
                    targetSpellWouldDestroyLandYouControl(gameData, ctx);
            case TargetSpellSharesColorWithControlledCreature ignored ->
                    targetSpellSharesColorWithControlledCreature(gameData, ctx);
        };
    }

    private boolean targetSpellManaValueAtMostGreatestControlledPermanentManaValue(
            GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        StackEntry targetSpell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.targetId()))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) return false;
        targetSpell = CastingPermissionService.spellAsEffectsSeeIt(targetSpell);

        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        int greatestManaValue = battlefield.stream()
                .mapToInt(permanent -> gameQueryService.getPermanentManaValue(gameData, permanent))
                .max()
                .orElse(0);
        Card spellFace = targetSpell.isCastWithAdventure()
                && targetSpell.getPhysicalCard().getBackFaceCard() != null
                ? targetSpell.getPhysicalCard().getBackFaceCard() : targetSpell.getCard();
        com.github.laxika.magicalvibes.model.ManaCost spellCost = targetSpell.isCastFaceDown() ? null
                : gameData.manaCostOf(spellFace);
        int targetManaValue = spellCost == null
                ? (targetSpell.isCastFaceDown() ? 0 : gameData.manaValueOf(targetSpell.getCard()))
                : spellCost.getManaValue() + targetSpell.getXValue() * spellCost.getXSymbolCount();
        return targetManaValue <= greatestManaValue;
    }

    private boolean targetSpellSharesColorWithControlledCreature(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        com.github.laxika.magicalvibes.model.StackEntry targetSpell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.targetId()))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) return false;

        Set<CardColor> spellColors = gameQueryService.getEffectiveCardColors(gameData,
                CastingPermissionService.spellAsEffectsSeeIt(targetSpell).getCard());
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (spellColors.isEmpty() || battlefield == null) return false;

        return battlefield.stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .map(permanent -> gameQueryService.getEffectiveColors(gameData, permanent))
                .anyMatch(creatureColors -> creatureColors.stream().anyMatch(spellColors::contains));
    }

    private boolean targetSpellWouldDestroyLandYouControl(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        StackEntry targetSpell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.targetId()))
                .findFirst()
                .orElse(null);
        if (targetSpell == null) return false;

        return targetSpell.getEffectsToResolve().stream()
                .anyMatch(effect -> effectWouldDestroyLandYouControl(
                        gameData, targetSpell, effect, ctx.controllerId()));
    }

    private boolean effectWouldDestroyLandYouControl(GameData gameData, StackEntry targetSpell,
                                                     CardEffect effect, UUID controllerId) {
        ConditionContext targetSpellContext = ConditionContext.forStackEntry(targetSpell);
        if (effect instanceof ConditionalEffect conditional) {
            return conditions.isMet(gameData, conditional.condition(), targetSpellContext, targetSpell.getEventValue())
                    && effectWouldDestroyLandYouControl(gameData, targetSpell, conditional.wrapped(), controllerId);
        }
        if (effect instanceof SequenceEffect sequence) {
            return sequence.steps().stream()
                    .anyMatch(step -> effectWouldDestroyLandYouControl(gameData, targetSpell, step, controllerId));
        }
        if (effect instanceof RemovalEffect removal && removal.removalKind() == RemovalKind.DESTROY) {
            return targetSpell.targetsForEffect(effect).stream()
                    .map(targetId -> gameQueryService.findPermanentById(gameData, targetId))
                    .anyMatch(target -> target != null
                            && gameQueryService.isLand(gameData, target)
                            && !gameQueryService.hasKeyword(gameData, target, Keyword.INDESTRUCTIBLE)
                            && !gameData.hasFloatingEffectOnPermanent(target.getId(),
                            RemoveDamageFromTargetLandInsteadOfNextDestructionEffect.class)
                            && controllerId.equals(gameQueryService.findPermanentController(gameData, target.getId()))
                            && (effect.targetSpec().predicate() == null
                            || conditions.matchesPermanent(gameData, target, effect.targetSpec().predicate(),
                            targetSpellContext)));
        }
        if (effect instanceof DestroyTargetPermanentEffect destroyAll && destroyAll.sweepsBoard()) {
            if (destroyAll.subject().declaresPlayerTarget()
                    && !controllerId.equals(targetSpell.getTargetId())) {
                return false;
            }
            return controlsMatchingLand(gameData, controllerId, destroyAll.setFilter(), targetSpellContext);
        }
        if (effect instanceof PlayerDestroysPermanentsEffect playerDestroys) {
            UUID affectedPlayerId = playerDestroys.player() instanceof PlayerSubject.You
                    ? targetSpell.getControllerId() : targetSpell.getTargetId();
            return controllerId.equals(affectedPlayerId)
                    && controlsMatchingLand(gameData, controllerId, playerDestroys.filter(), targetSpellContext);
        }
        return false;
    }

    private boolean controlsMatchingLand(GameData gameData, UUID controllerId,
                                         PermanentPredicate filter, ConditionContext ctx) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        return battlefield != null && battlefield.stream()
                .filter(permanent -> gameQueryService.isLand(gameData, permanent))
                .filter(permanent -> !gameQueryService.hasKeyword(gameData, permanent, Keyword.INDESTRUCTIBLE))
                .filter(permanent -> !gameData.hasFloatingEffectOnPermanent(permanent.getId(),
                        RemoveDamageFromTargetLandInsteadOfNextDestructionEffect.class))
                .anyMatch(permanent -> conditions.matchesPermanent(gameData, permanent, filter, ctx));
    }

    /**
     * What mana was spent to cast {@code ctx}'s source: what the permanent the spell became recorded as it resolved
     * (CR 400.7d); for a source that isn't a permanent, the payment of the spell that is cast or on the stack, none for
     * a copy of a spell (CR 707.10).
     */
    private static ManaSpentOnCast manaSpentOnCast(GameData gameData, ConditionContext ctx) {
        if (ctx.sourcePermanent() != null) {
            return ctx.sourcePermanent().getManaSpentOnCast();
        }
        return ctx.sourceCard() == null || ctx.copiedSpell() ? ManaSpentOnCast.NONE
                : gameData.manaSpentOnCast(ctx.sourceCard().getId());
    }

    private boolean targetPlayerIsAfraidOfController(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID targetPlayerId = ctx.targetId();
        if (controllerId == null || targetPlayerId == null || controllerId.equals(targetPlayerId)) {
            return false;
        }

        boolean afraidOfEntry = EntryHistory.entriesUnder(gameData.turnHistory(), controllerId)
                .anyMatch(entry -> EntryHistory.enteredAsFaceDownCreature(entry)
                        || isAfraidOfCard(EntryHistory.enteredAs(entry)));
        if (afraidOfEntry) {
            return true;
        }
        // A Horror, Nightmare, enchantment or face-down creature the controller controlled attacked them, as it was
        // declared, whatever happened to it since (an attack on a planeswalker or battle scares no one).
        return AttackHistory.playerAttackedWith(gameData.turnHistory(), targetPlayerId, controllerId,
                this::isAfraidOfAttacker);
    }

    private boolean isAfraidOfCard(Card card) {
        return card.hasType(CardType.CREATURE) && (card.hasType(CardType.ENCHANTMENT)
                || card.getSubtypes().contains(CardSubtype.HORROR)
                || card.getSubtypes().contains(CardSubtype.NIGHTMARE));
    }

    /** Whether an attacker, as it was declared, makes the player it attacked afraid of its controller. */
    private boolean isAfraidOfAttacker(Permanent declared) {
        Card card = declared.getCard();
        return declared.isFaceDown() || card.hasType(CardType.ENCHANTMENT)
                || card.getSubtypes().contains(CardSubtype.HORROR)
                || card.getSubtypes().contains(CardSubtype.NIGHTMARE);
    }

    private boolean targetToughnessAtMostControllerGraveyardCount(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        int graveyardSize = graveyard == null ? 0 : (int) graveyard.stream().filter(card -> !card.isToken()).count();
        return gameQueryService.getEffectiveToughness(gameData, target) <= graveyardSize;
    }

    private boolean targetManaValueAtMostControllerGraveyardCount(GameData gameData, ConditionContext ctx) {
        if (ctx.controllerId() == null || ctx.targetId() == null) return false;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target == null) return false;
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        int graveyardSize = graveyard == null ? 0 : (int) graveyard.stream().filter(card -> !card.isToken()).count();
        return gameQueryService.getPermanentManaValue(gameData, target) <= graveyardSize;
    }

    private boolean targetGraveyardCardManaValueAtMost(GameData gameData, ConditionContext ctx, int maxManaValue) {
        Card target = ctx.targetId() == null
                ? null
                : gameQueryService.findCardInGraveyardById(gameData, ctx.targetId());
        return target != null && gameData.manaValueOf(target) <= maxManaValue;
    }

    /**
     * The graveyard target of the resolving entry whose step results {@code ctx} reads: its target, or the one card a
     * triggered ability targets in a graveyard (kept among its target cards), compared with the step's amount.
     */
    private boolean targetGraveyardCardManaValueEqualsStepAmount(GameData gameData, ConditionContext ctx,
                                                                 StepKind kind) {
        if (ctx.resolutionResults() == null) {
            return false;
        }
        UUID targetId = ctx.targetId();
        StackEntry resolving = gameData.resolvingEntry != null
                ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
        if (targetId == null && resolving != null && resolving.getResolutionResults() == ctx.resolutionResults()
                && resolving.getTargetCardIds().size() == 1) {
            targetId = resolving.getTargetCardIds().getFirst();
        }
        Card target = targetId == null ? null : gameQueryService.findCardInGraveyardById(gameData, targetId);
        return target != null && gameData.manaValueOf(target) == ctx.resolutionResults().outcome(kind).amount();
    }

    private boolean targetGraveyardCardMatches(GameData gameData, ConditionContext ctx,
                                               TargetGraveyardCardMatches condition) {
        // The card of a target group is among the entry's target cards, whatever else it targets.
        StackEntry resolving = ctx.resolvingEntry();
        UUID targetId = resolving != null && resolving.getTargetCardIds().size() == 1
                ? resolving.getTargetCardIds().getFirst() : ctx.targetId();
        Card target = targetId == null ? null : gameQueryService.findCardInGraveyardById(gameData, targetId);
        UUID sourceCardId = ctx.sourceCard() != null ? ctx.sourceCard().getId() : null;
        return target != null && predicateEvaluationService.matchesCardPredicate(
                target, conditions.boundCardFilter(gameData, ctx, condition.filter()), sourceCardId, gameData, ctx.controllerId());
    }

    private boolean targetGraveyardCardManaValueAtLeast(GameData gameData, ConditionContext ctx, int minManaValue) {
        Card target = ctx.targetId() == null
                ? null
                : gameQueryService.findCardInGraveyardById(gameData, ctx.targetId());
        return target != null && gameData.manaValueOf(target) >= minManaValue;
    }

    /** The context's target player, or the controller of the targeted permanent; {@code null} when there is none. */
    private UUID judgedPlayer(GameData gameData, ConditionContext ctx) {
        if (ctx.targetId() == null) {
            return null;
        }
        if (gameData.playerIds.contains(ctx.targetId())) {
            return ctx.targetId();
        }
        return gameQueryService.findPermanentController(gameData, ctx.targetId());
    }
}
