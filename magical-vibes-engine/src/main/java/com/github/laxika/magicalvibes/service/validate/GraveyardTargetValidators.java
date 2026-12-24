package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.GrantTargetCreatureCardGraveyardCastAndCopyActivatedAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PlayTargetCardFromGraveyardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardFromOpponentGraveyardOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedReturnTargetAndSacrificedCardsEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GraveyardTargetValidators {

    private final TargetValidationService tvs;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;

    @ValidatesTarget(RegisterDelayedReturnTargetAndSacrificedCardsEffect.class)
    public Optional<GameText> validateDelayedReturnTargetAndSacrificedCards(TargetValidationContext ctx) {
        if (ctx.targetZone() != Zone.GRAVEYARD) {
            return Optional.of(GameText.plain("Spell requires a graveyard target"));
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Spell requires a target card"));
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
        if (graveyardCard == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        if (!gameQueryService.cardHasType(graveyardCard, CardType.CREATURE, ctx.gameData())) {
            return Optional.of(GameText.plain("Target must be a creature card"));
        }
        UUID controllerId = tvs.findSourcePermanentController(ctx);
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(ctx.gameData(), ctx.targetId());
        if (controllerId != null && graveyardOwnerId != null && !graveyardOwnerId.equals(controllerId)) {
            return Optional.of(GameText.plain("Target must be in your graveyard"));
        }
        return Optional.empty();
    }

    @ValidatesTarget(ReturnCardFromGraveyardEffect.class)
    public Optional<GameText> validateReturnCardFromGraveyard(TargetValidationContext ctx, ReturnCardFromGraveyardEffect effect) {
        if (!effect.targetGraveyard()) {
            return Optional.empty(); // Non-targeting effects choose at resolution time
        }
        if (ctx.targetZone() != Zone.GRAVEYARD && effect.targetGroup() >= 0) {
            return Optional.empty();
        }
        if (ctx.targetZone() != Zone.GRAVEYARD) {
            return Optional.of(GameText.plain("Effect requires a graveyard target"));
        }
        if (ctx.targetId() == null) {
            if (effect.upTo()) {
                return Optional.empty();
            }
            return Optional.of(GameText.plain("Effect requires a target card"));
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
        if (graveyardCard == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(ctx.gameData(), ctx.targetId());
        UUID sourceCardId = ctx.sourceCard() == null ? null : ctx.sourceCard().getId();
        if (effect.filter() != null
                && !(effect.filter() instanceof CardSharesCardTypeWithImprintedCardPredicate)
                && !predicateEvaluationService.matchesCardPredicate(
                graveyardCard, effect.filter(), sourceCardId, ctx.gameData(), graveyardOwnerId,
                ctx.sourcePermanentId(), ctx.sourcePowerAtTrigger(), ctx.xValue(),
                ctx.sourcePermanentSnapshot(), ctx.eventValue(), ctx.gainLink())) {
            String label = CardPredicateUtils.describeFilter(effect.filter());
            return Optional.of(GameText.plain("Target card must be a " + label));
        }
        UUID controllerId = ctx.sourceControllerId() != null
                ? ctx.sourceControllerId() : tvs.findSourcePermanentController(ctx);
        if (effect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD) {
            if (controllerId != null && graveyardOwnerId != null && !graveyardOwnerId.equals(controllerId)) {
                return Optional.of(GameText.plain("Target must be in your graveyard"));
            }
        } else if (effect.source() == GraveyardSearchScope.OPPONENT_GRAVEYARD
                && controllerId != null && controllerId.equals(graveyardOwnerId)) {
            return Optional.of(GameText.plain("Target must be in an opponent's graveyard"));
        }
        if (effect.targetPutIntoGraveyardFromBattlefieldThisTurn()) {
            boolean tracked = graveyardOwnerId != null
                    && com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(ctx.gameData().turnHistory())
                            .contains(ctx.targetId());
            if (!tracked) {
                return Optional.of(GameText.plain(
                        "Target must be a card put into a graveyard from the battlefield this turn"));
            }
        }
        if (effect.targetPutIntoGraveyardFromAnywhereThisTurn()) {
            boolean tracked = graveyardOwnerId != null
                    && ZoneMoveHistory.inGraveyardSinceArrival(ctx.gameData().turnHistory(), graveyardOwnerId,
                            ctx.targetId(), move -> true);
            if (!tracked) {
                return Optional.of(GameText.plain("Target must be a card put into a graveyard this turn"));
            }
        }
        if (effect.targetPutIntoGraveyardFromLibraryThisTurn()) {
            boolean milled = graveyardOwnerId != null
                    && ZoneMoveHistory.inGraveyardSinceArrival(ctx.gameData().turnHistory(), graveyardOwnerId,
                    ctx.targetId(), ZoneMoveHistory.CardMove::fromLibrary);
            if (!milled) {
                return Optional.of(GameText.plain(
                        "Target must be a card put into a graveyard from a library this turn"));
            }
        }
        if (effect.targetMilledThisTurn()) {
            boolean milled = graveyardOwnerId != null
                    && ZoneMoveHistory.inGraveyardSinceArrival(ctx.gameData().turnHistory(), graveyardOwnerId,
                    ctx.targetId(), ZoneMoveHistory.CardMove::milled);
            if (!milled) {
                return Optional.of(GameText.plain("Target must be a card milled this turn"));
            }
        }
        if (effect.targetDiscardedOrPutIntoGraveyardFromLibraryThisTurn()) {
            boolean discardedOrMilled = graveyardOwnerId != null
                    && (LibraryHistory.discardedAndInGraveyard(ctx.gameData().turnHistory(), graveyardOwnerId,
                    ctx.targetId())
                    || ZoneMoveHistory.inGraveyardSinceArrival(ctx.gameData().turnHistory(), graveyardOwnerId,
                    ctx.targetId(), ZoneMoveHistory.CardMove::fromLibrary));
            if (!discardedOrMilled) {
                return Optional.of(GameText.plain(
                        "Target must have been discarded or put into a graveyard from a library this turn"));
            }
        }
        if (effect.targetNotPutIntoGraveyardThisCombat()) {
            boolean tracked = graveyardOwnerId != null
                    && ctx.gameData().cardsPutIntoGraveyardThisCombat
                            .getOrDefault(graveyardOwnerId, Set.of())
                            .contains(ctx.targetId());
            if (tracked) {
                return Optional.of(GameText.plain("Target can't have been put into a graveyard during this combat"));
            }
        }
        int requiredManaValue = effect.requiredManaValue(ctx.xValue());
        if (effect.requiresManaValueEqualsX()
                && !ctx.deferCostDerivedXValueChecks()
                && ctx.gameData().manaValueOf(graveyardCard) != requiredManaValue) {
            if (effect.manaValueXOffset() == 0) {
                return Optional.of(GameText.plain("Target card's mana value must equal X (" + ctx.xValue() + ")"));
            }
            return Optional.of(GameText.plain("Target card's mana value must equal X plus "
                    + effect.manaValueXOffset() + " (" + requiredManaValue + ")"));
        }
        if (effect.requiresManaValueAtMostX()
                && !ctx.deferCostDerivedXValueChecks()
                && ctx.gameData().manaValueOf(graveyardCard) > requiredManaValue) {
            if (effect.manaValueXOffset() == 0) {
                return Optional.of(GameText.plain("Target card's mana value must be " + ctx.xValue() + " or less"));
            }
            return Optional.of(GameText.plain("Target card's mana value must be X plus "
                    + effect.manaValueXOffset() + " or less (" + requiredManaValue + ")"));
        }
        if (effect.maxManaValueEqualsLifeGainedThisTurn()) {
            UUID sourceControllerId = ctx.sourceControllerId() != null
                    ? ctx.sourceControllerId() : tvs.findSourcePermanentController(ctx);
            int lifeGained = sourceControllerId == null
                    ? 0 : ctx.gameData().getLifeGainedThisTurn(sourceControllerId);
            if (ctx.gameData().manaValueOf(graveyardCard) > lifeGained) {
                return Optional.of(GameText.plain(
                        "Target card's mana value must be " + lifeGained + " or less"));
            }
        }
        if (effect.maxManaValueEqualsLifeLostThisTurn()) {
            UUID sourceControllerId = ctx.sourceControllerId() != null
                    ? ctx.sourceControllerId() : tvs.findSourcePermanentController(ctx);
            int lifeLost = sourceControllerId == null
                    ? 0 : LifeHistory.lifeLost(ctx.gameData().turnHistory(), sourceControllerId);
            if (ctx.gameData().manaValueOf(graveyardCard) > lifeLost) {
                return Optional.of(GameText.plain(
                        "Target card's mana value must be " + lifeLost + " or less"));
            }
        }
        return Optional.empty();
    }

    @ValidatesTarget(GrantTargetCreatureCardGraveyardCastAndCopyActivatedAbilitiesEffect.class)
    public Optional<GameText> validateGrantTargetCreatureCardGraveyardCastAndCopyActivatedAbilities(TargetValidationContext ctx) {
        if (ctx.targetZone() != Zone.GRAVEYARD) {
            return Optional.of(GameText.plain("Ability requires a graveyard target"));
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Ability requires a target card"));
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
        if (graveyardCard == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        if (!gameQueryService.cardHasType(graveyardCard, CardType.CREATURE, ctx.gameData())) {
            return Optional.of(GameText.plain("Target must be a creature card"));
        }
        return Optional.empty();
    }

    @ValidatesTarget(ExileCardsEffect.class)
    public Optional<GameText> validateExileGraveyardCards(TargetValidationContext ctx, ExileCardsEffect effect) {
        if (ctx.targetId() == null && effect.allowZeroTargets()) return Optional.empty();
        // Runs unconditionally for the class; gate the per-scope checks. The opponent-multi-card scope
        // is validated separately in TargetLegalityService.checkMultiTargetGraveyardAbility, and the
        // OWN / ALL_* scopes take no single validated target here.
        if (effect.scope() == GraveyardExileScope.TARGET_PLAYER_ENTIRE) {
            return tvs.checkTargetPlayer(ctx);
        }
        if (effect.scope() != GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD
                && effect.scope() != GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD) {
            return Optional.empty();
        }
        if (ctx.targetZone() != Zone.GRAVEYARD) {
            return Optional.of(GameText.plain("Ability requires a graveyard target"));
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Ability requires a target card"));
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
        if (graveyardCard == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        if (effect.scope() == GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD) {
            UUID controllerId = ctx.sourceControllerId() != null
                    ? ctx.sourceControllerId() : tvs.findSourcePermanentController(ctx);
            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(
                    ctx.gameData(), ctx.targetId());
            if (controllerId != null && graveyardOwnerId != null
                    && !controllerId.equals(graveyardOwnerId)) {
                return Optional.of(GameText.plain("Target must be in your graveyard"));
            }
        }
        UUID sourceCardId = ctx.sourceCard() == null ? null : ctx.sourceCard().getId();
        if (effect.filter() != null && !predicateEvaluationService.matchesCardPredicate(
                graveyardCard, effect.filter(), sourceCardId, ctx.gameData(),
                gameQueryService.findGraveyardOwnerById(ctx.gameData(), ctx.targetId()),
                ctx.sourcePermanentId(), ctx.sourcePowerAtTrigger(), ctx.xValue(),
                ctx.sourcePermanentSnapshot(), ctx.eventValue(), ctx.gainLink())) {
            return Optional.of(GameText.plain("Target must be a " + CardPredicateUtils.describeFilter(effect.filter())));
        }
        return Optional.empty();
    }

    @ValidatesTarget(PlayTargetCardFromGraveyardWithoutPayingManaCostEffect.class)
    public Optional<GameText> validatePlayTargetCardFromGraveyardWithoutPaying(
                          TargetValidationContext ctx, PlayTargetCardFromGraveyardWithoutPayingManaCostEffect effect) {
        if (ctx.targetZone() != Zone.GRAVEYARD) {
            return Optional.of(GameText.plain("Ability requires a graveyard target"));
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Ability requires a target card"));
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
        if (graveyardCard == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        if (effect.filter() != null && !predicateEvaluationService.matchesCardPredicate(graveyardCard, effect.filter(), null, ctx.gameData())) {
            String label = CardPredicateUtils.describeFilter(effect.filter());
            return Optional.of(GameText.plain("Target must be a " + label));
        }
        UUID controllerId = tvs.findSourcePermanentController(ctx);
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(ctx.gameData(), ctx.targetId());
        if (graveyardOwnerId != null && controllerId != null && !graveyardOwnerId.equals(controllerId)) {
            return Optional.of(GameText.plain("Target must be in your graveyard"));
        }
        return Optional.empty();
    }

    @ValidatesTarget(PutCardFromOpponentGraveyardOntoBattlefieldEffect.class)
    public Optional<GameText> validatePutCardFromOpponentGraveyard(TargetValidationContext ctx,
                                                                   PutCardFromOpponentGraveyardOntoBattlefieldEffect effect) {
        if (ctx.targetZone() != Zone.GRAVEYARD) {
            return Optional.of(GameText.plain("Ability requires a graveyard target"));
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Ability requires a target card"));
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
        if (graveyardCard == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        if (effect.filter() != null
                && !predicateEvaluationService.matchesCardPredicate(graveyardCard, effect.filter(), null, ctx.gameData())) {
            String label = CardPredicateUtils.describeFilter(effect.filter());
            return Optional.of(GameText.plain("Target must be a " + label));
        }
        if (effect.requireManaValueEqualsX() && ctx.gameData().manaValueOf(graveyardCard) != ctx.xValue()) {
            return Optional.of(GameText.plain("Target card's mana value must equal X (" + ctx.xValue() + ")"));
        }
        if (effect.maxManaValue() != null && !effect.checkManaValueOnlyOnResolution()) {
            UUID controllerId = ctx.sourceControllerId() != null
                    ? ctx.sourceControllerId() : tvs.findSourcePermanentController(ctx);
            int maxManaValue = amountEvaluationService.evaluate(
                    ctx.gameData(), effect.maxManaValue(), AmountContext.forCasting(controllerId));
            if (ctx.gameData().manaValueOf(graveyardCard) > maxManaValue) {
                return Optional.of(GameText.plain(
                        "Target card's mana value must be " + maxManaValue + " or less"));
            }
        }
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(ctx.gameData(), ctx.targetId());
        UUID controllerId = tvs.findSourcePermanentController(ctx);
        if (graveyardOwnerId != null && graveyardOwnerId.equals(controllerId)) {
            return Optional.of(GameText.plain("Target must be in an opponent's graveyard"));
        }
        return Optional.empty();
    }
}
