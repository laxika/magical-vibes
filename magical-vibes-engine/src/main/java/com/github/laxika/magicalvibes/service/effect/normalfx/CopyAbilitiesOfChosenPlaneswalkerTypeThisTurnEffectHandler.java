package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyAbilitiesOfChosenPlaneswalkerTypeThisTurnEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Creates the delayed "until end of turn, whenever you activate an ability of a planeswalker of that type, copy that
 * ability" ability with the type the resolution chose (CR 603.7a), whose source is the resolving object's (CR 603.7e).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CopyAbilitiesOfChosenPlaneswalkerTypeThisTurnEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyAbilitiesOfChosenPlaneswalkerTypeThisTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CardSubtype type = entry.getChosenSubtypes().get(entry.getControllerId());
        if (type == null) {
            return;
        }
        var copies = (CopyAbilitiesOfChosenPlaneswalkerTypeThisTurnEffect) effect;
        gameData.addDelayedAbility(TemporaryGlobalTriggeredAbility.thisTurn(
                entry.getControllerId(), entry.getCard(), copies.delayedAbility(type), entry.getSourcePermanentId()));
        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                " copies abilities of " + type.getDisplayName() + " planeswalkers activated this turn."));
        log.info("Game {} - {} creates a delayed copy of {} planeswalkers' abilities this turn",
                gameData.id, entry.getCard().getName(), type);
    }
}
