package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardFromGraveyardOrExileToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExchangeTargetAnteCardWithTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.AdjustChosenCounterOnTargetEffect;
import com.github.laxika.magicalvibes.model.effect.AdjustTimeCountersOnTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardFromExileToHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * Escape-hatch validator for the exile family. The structural "exile target permanent / creature"
 * effects now carry a harmful {@code TargetSpec} interpreted by {@code TargetValidationService}
 * (PERMANENT / CREATURE, honouring protection); exile-zone card effects retain validators because
 * the EXILE category needs face-up and effect-specific checks beyond structural target typing.
 */
@Service
@RequiredArgsConstructor
public class ExileTargetValidators {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    @ValidatesTarget(AdjustChosenCounterOnTargetEffect.class)
    public Optional<GameText> validateAdjustChosenCounterOnTarget(TargetValidationContext ctx,
                                                                   AdjustChosenCounterOnTargetEffect effect) {
        if (ctx.targetZone() != Zone.EXILE) {
            return Optional.empty();
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Effect requires a target card"));
        }
        ExiledCardEntry exiled = ctx.gameData().findExiledCard(ctx.targetId());
        if (exiled == null || exiled.faceDown()) {
            return Optional.of(GameText.plain("Target card must be face up in exile"));
        }
        if (!com.github.laxika.magicalvibes.service.effect.normalfx.RemoveTimeCounterFromExiledCardEffectHandler
                .isSuspended(ctx.gameData(), exiled)) {
            return Optional.of(GameText.plain("Target card must be suspended"));
        }
        if (effect.suspendedCardOwnedOnly()) {
            UUID controllerId = ctx.sourceControllerId() != null
                    ? ctx.sourceControllerId() : findSourceController(ctx);
            if (controllerId == null || !controllerId.equals(exiled.ownerId())) {
                return Optional.of(GameText.plain("Target card must be owned by the ability controller"));
            }
        }
        return Optional.empty();
    }

    @ValidatesTarget(ReturnTargetCardFromExileToHandEffect.class)
    public Optional<GameText> validateReturnTargetCardFromExile(TargetValidationContext ctx, ReturnTargetCardFromExileToHandEffect effect) {
        if (ctx.targetZone() != Zone.EXILE) {
            return Optional.of(GameText.plain("Effect requires an exile target"));
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Effect requires a target card"));
        }
        Card exiledCard = gameQueryService.findCardInExileById(ctx.gameData(), ctx.targetId());
        if (exiledCard == null) {
            return Optional.of(GameText.plain("Target card not found in exile"));
        }
        if (effect.ownedOnly() && ctx.sourceControllerId() != null) {
            ExiledCardEntry exiledEntry = ctx.gameData().findExiledCard(ctx.targetId());
            if (exiledEntry == null || !ctx.sourceControllerId().equals(exiledEntry.ownerId())) {
                return Optional.of(GameText.plain("Target must be an exiled card you own"));
            }
        }
        ExiledCardEntry exiled = ctx.gameData().findExiledCard(ctx.targetId());
        if (exiled == null || exiled.faceDown()) {
            return Optional.of(GameText.plain("Target card must be face up in exile"));
        }
        if (effect.ownedOnly() && ctx.sourceControllerId() != null
                && !ctx.gameData().getPlayerExiledCards(ctx.sourceControllerId()).stream()
                .anyMatch(card -> card.getId().equals(ctx.targetId()))) {
            return Optional.of(GameText.plain("Target card must be in the controller's exile"));
        }
        if (effect.filter() != null && !predicateEvaluationService.matchesCardPredicate(exiledCard, effect.filter(), null, ctx.gameData())) {
            String label = CardPredicateUtils.describeFilter(effect.filter());
            return Optional.of(GameText.plain("Target card must be a " + label));
        }
        return Optional.empty();
    }

    @ValidatesTarget(ReturnToHandEffect.class)
    public Optional<GameText> validateReturnToHandTarget(TargetValidationContext ctx, ReturnToHandEffect effect) {
        if (!effect.orSuspendedCard()
                || ctx.targetZone() != Zone.EXILE) {
            return Optional.empty();
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Effect requires a target card"));
        }
        ExiledCardEntry exiled = ctx.gameData().findExiledCard(ctx.targetId());
        if (exiled == null || !com.github.laxika.magicalvibes.service.effect.normalfx.RemoveTimeCounterFromExiledCardEffectHandler
                .isSuspended(ctx.gameData(), exiled)) {
            return Optional.of(GameText.plain("Target card must be suspended"));
        }
        return Optional.empty();
    }

    @ValidatesTarget(ReturnTargetCardFromGraveyardOrExileToHandEffect.class)
    public Optional<GameText> validateReturnTargetCardFromGraveyardOrExile(
                          TargetValidationContext ctx, ReturnTargetCardFromGraveyardOrExileToHandEffect effect) {
        if (ctx.targetZone() == Zone.GRAVEYARD) {
            Card targetCard = gameQueryService.findCardInGraveyardById(ctx.gameData(), ctx.targetId());
            if (targetCard == null) {
                return Optional.of(GameText.plain("Target card not found in your graveyard"));
            }
            if (ctx.sourceControllerId() != null
                    && !ctx.sourceControllerId().equals(gameQueryService.findGraveyardOwnerById(ctx.gameData(), ctx.targetId()))) {
                return Optional.of(GameText.plain("Target card must be in your graveyard"));
            }
            if (!predicateEvaluationService.matchesCardPredicate(targetCard, effect.graveyardFilter(), null, ctx.gameData())) {
                return Optional.of(GameText.plain("Target card must be a "
                        + CardPredicateUtils.describeFilter(effect.graveyardFilter())));
            }
            return Optional.empty();
        }
        if (ctx.targetZone() != Zone.EXILE) {
            return Optional.of(GameText.plain("Effect requires a graveyard or exile target"));
        }
        Card exiledCard = gameQueryService.findCardInExileById(ctx.gameData(), ctx.targetId());
        if (exiledCard == null) {
            return Optional.of(GameText.plain("Target card not found in exile"));
        }
        if (effect.exileOwnedOnly() && ctx.sourceControllerId() != null
                && !ctx.sourceControllerId().equals(gameQueryService.findExileOwnerById(ctx.gameData(), ctx.targetId()))) {
            return Optional.of(GameText.plain("Target must be an exiled card you own"));
        }
        if (!predicateEvaluationService.matchesCardPredicate(exiledCard, effect.exileFilter(), null, ctx.gameData())) {
            return Optional.of(GameText.plain("Target card must be a "
                    + CardPredicateUtils.describeFilter(effect.exileFilter())));
        }
        return Optional.empty();
    }

    @ValidatesTarget(ExchangeTargetAnteCardWithTopOfLibraryEffect.class)
    public Optional<GameText> validateExchangeTargetAnteCard(TargetValidationContext ctx,
                                                             ExchangeTargetAnteCardWithTopOfLibraryEffect effect) {
        if (ctx.targetZone() != Zone.EXILE) {
            return Optional.of(GameText.plain("Effect requires an ante target"));
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Effect requires a target card"));
        }
        ExiledCardEntry anteEntry = ctx.gameData().findExiledCard(ctx.targetId());
        if (anteEntry == null || !ctx.gameData().antedCardIds.contains(ctx.targetId())) {
            return Optional.of(GameText.plain("Target card must be in the ante"));
        }
        return Optional.empty();
    }

    @ValidatesTarget(AdjustTimeCountersOnTargetEffect.class)
    public Optional<GameText> validateAdjustTimeCountersOnTarget(TargetValidationContext ctx,
                                                                 AdjustTimeCountersOnTargetEffect effect) {
        if (ctx.targetZone() != Zone.EXILE) {
            if (effect.add()) {
                var target = gameQueryService.findPermanentById(ctx.gameData(), ctx.targetId());
                if (target == null || target.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.TIME) == 0) {
                    return Optional.of(GameText.plain("Target permanent must have a time counter"));
                }
            }
            return Optional.empty();
        }
        if (ctx.targetId() == null) {
            return Optional.of(GameText.plain("Effect requires a target card"));
        }
        ExiledCardEntry exiled = ctx.gameData().findExiledCard(ctx.targetId());
        if (exiled == null || !ctx.gameData().isSuspended(ctx.targetId())) {
            return Optional.of(GameText.plain("Target card must be suspended"));
        }
        return Optional.empty();
    }

    private UUID findSourceController(TargetValidationContext ctx) {
        if (ctx.sourceCard() == null) {
            return null;
        }
        for (UUID playerId : ctx.gameData().orderedPlayerIds) {
            if (ctx.gameData().playerBattlefields.getOrDefault(playerId, java.util.List.of()).stream()
                    .anyMatch(permanent -> permanent.getCard() == ctx.sourceCard())) {
                return playerId;
            }
        }
        return null;
    }
}
