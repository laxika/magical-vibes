package com.github.laxika.magicalvibes.service.effect.normalfx;

import lombok.RequiredArgsConstructor;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostTargetCreatureSpellEffect;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Applies a perpetual power/toughness change to a targeted creature spell's card. Whether it is a creature spell is
 * judged as effects see the spell: one cast face down is a creature spell (CR 708.2, 708.4).
 */
@Component
@RequiredArgsConstructor
public class PerpetuallyBoostTargetCreatureSpellEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallyBoostTargetCreatureSpellEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var boost = (PerpetuallyBoostTargetCreatureSpellEffect) effect;
        List<UUID> boundTargets = entry.targetsForBoundEffectGroup(effect);
        UUID targetId = boundTargets == null
                ? entry.getTargetId()
                : boundTargets.stream().findFirst().orElse(null);
        if (targetId == null) {
            return;
        }

        StackEntry targetSpell = gameData.stack.stream()
                .filter(stackEntry -> stackEntry.isIdentifiedBy(targetId))
                .findFirst()
                .orElse(null);
        StackEntry seen = CastingPermissionService.spellAsEffectsSeeIt(targetSpell);
        if (seen == null || seen.getCard() == null || !gameQueryService.cardHasType(seen.getCard(), CardType.CREATURE,
                gameData, seen.getControllerId())) {
            return;
        }

        PerpetualCardPowerToughnessSupport.remember(gameData, targetSpell.getCard(),
                boost.powerBoost(), boost.toughnessBoost());
    }
}
