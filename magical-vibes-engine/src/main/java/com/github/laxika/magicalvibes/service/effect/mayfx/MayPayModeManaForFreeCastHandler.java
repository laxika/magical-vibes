package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayModeManaForFreeCastEffect;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Pays (or doesn't) the mana a free-cast modal spell's chosen modes cost, then the cast goes on or the card isn't cast
 * ({@link ExileFreeCastQueueSupport#completeModeManaOffer}).
 */
@Component
@RequiredArgsConstructor
public class MayPayModeManaForFreeCastHandler implements MayEffectHandlerBean {

    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayPayModeManaForFreeCastEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        MayPayModeManaForFreeCastEffect offer = ability.effects().stream()
                .filter(MayPayModeManaForFreeCastEffect.class::isInstance)
                .map(MayPayModeManaForFreeCastEffect.class::cast)
                .findFirst().orElseThrow();
        exileFreeCastQueueSupport.completeModeManaOffer(gameData, player, ability, offer, accepted);
    }
}
