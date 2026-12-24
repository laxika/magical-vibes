package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ReturnCardExiledWithSourceToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReturnCardExiledWithSourceToBattlefieldEffectTargetValidator {

    private final PredicateEvaluationService predicateEvaluationService;

    public ReturnCardExiledWithSourceToBattlefieldEffectTargetValidator(
            PredicateEvaluationService predicateEvaluationService) {
        this.predicateEvaluationService = predicateEvaluationService;
    }

    @ValidatesTarget(ReturnCardExiledWithSourceToBattlefieldEffect.class)
    public Optional<GameText> validate(TargetValidationContext ctx,
                                        ReturnCardExiledWithSourceToBattlefieldEffect effect) {
        if (!effect.targeted()) {
            return Optional.empty();
        }
        if (ctx.targetZone() != Zone.EXILE || ctx.targetId() == null) {
            return Optional.of(GameText.plain("Effect requires a target card in exile"));
        }

        ExiledCardEntry exiled = ctx.gameData().findExiledCard(ctx.targetId());
        if (exiled == null || exiled.faceDown()) {
            return Optional.of(GameText.plain("Target card is not face up in exile"));
        }
        if (effect.filter() != null && !predicateEvaluationService.matchesCardPredicate(
                exiled.card(), effect.filter(), ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), ctx.gameData())) {
            return Optional.of(GameText.plain("Target card does not match the effect"));
        }
        if (effect.requiresManaValueEqualsX() && ctx.gameData().manaValueOf(exiled.card()) != ctx.xValue()) {
            return Optional.of(GameText.plain("Target card's mana value must equal X"));
        }

        Permanent source = ctx.sourcePermanentSnapshot() != null
                ? ctx.sourcePermanentSnapshot()
                : findSourcePermanent(ctx);
        if (source == null || !exiled.exiledWith(source.getId(), ctx.sourceCard())) {
            return Optional.of(GameText.plain("Target card was not exiled with this permanent"));
        }
        return Optional.empty();
    }

    private Permanent findSourcePermanent(TargetValidationContext ctx) {
        if (ctx.sourceCard() == null) {
            return null;
        }
        UUID sourceCardId = ctx.sourceCard().getId();
        for (UUID playerId : ctx.gameData().orderedPlayerIds) {
            for (Permanent permanent : ctx.gameData().playerBattlefields
                    .getOrDefault(playerId, List.of())) {
                if (permanent.getCard().getId().equals(sourceCardId)
                        || permanent.getOriginalCard().getId().equals(sourceCardId)) {
                    return permanent;
                }
            }
        }
        return null;
    }
}
