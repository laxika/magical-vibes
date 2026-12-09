package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayKickerForFreeCastEffect;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Pays (or skips) the kicker of a spell being cast without paying its mana cost, as it is announced (CR 601.2b), then
 * the cast goes on ({@link FreeCastCostAnnouncementSupport#completeKickerOffer}).
 */
@Component
@RequiredArgsConstructor
public class MayPayKickerForFreeCastHandler implements MayEffectHandlerBean {

    private final FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayPayKickerForFreeCastEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        MayPayKickerForFreeCastEffect offer = ability.effects().stream()
                .filter(MayPayKickerForFreeCastEffect.class::isInstance).map(MayPayKickerForFreeCastEffect.class::cast)
                .findFirst().orElseThrow();
        freeCastCostAnnouncementSupport.completeKickerOffer(gameData, player, ability, offer, accepted);
    }
}
