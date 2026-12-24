package com.github.laxika.magicalvibes.service.validate;

import lombok.RequiredArgsConstructor;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfExiledCreatureWithSourceEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreateTokenCopyOfExiledCreatureWithSourceEffectTargetValidator {

    private final GameQueryService gameQueryService;

    @ValidatesTarget(CreateTokenCopyOfExiledCreatureWithSourceEffect.class)
    public Optional<GameText> validate(TargetValidationContext ctx,
                                       CreateTokenCopyOfExiledCreatureWithSourceEffect effect) {
        if (!effect.targeted()) {
            return Optional.empty();
        }
        if (ctx.targetZone() != Zone.EXILE || ctx.targetId() == null) {
            return Optional.of(GameText.plain("Effect requires a target creature card in exile"));
        }

        ExiledCardEntry exiled = ctx.gameData().findExiledCard(ctx.targetId());
        if (exiled == null || exiled.faceDown()) {
            return Optional.of(GameText.plain("Target card is not face up in exile"));
        }
        if (!gameQueryService.cardHasType(exiled.card(), CardType.CREATURE, ctx.gameData())) {
            return Optional.of(GameText.plain("Target card must be a creature"));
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
