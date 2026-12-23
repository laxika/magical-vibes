package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ApproachOfTheSecondSunEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.WinGameEffect;
import lombok.RequiredArgsConstructor;
import com.github.laxika.magicalvibes.service.GameLogService;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ApproachOfTheSecondSunEffectHandler implements NormalEffectHandlerBean {

    /** "Seventh from the top" as a 0-based library index. */
    private static final int SEVENTH_FROM_TOP = 6;

    private final WinGameEffectHandler winGameEffectHandler;
    private final LifeSupport lifeSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ApproachOfTheSecondSunEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        // "Your hand" and "you've cast" are the controller's (CR 109.5), who may have gained control of the spell or cast
        // it from another player's hand.
        boolean castFromYourHand = !entry.isUncastCopy() && entry.wasCastFrom(Zone.HAND);
        // A spell its controller cast is already in the count and is no other spell.
        int thisCast = controllerId.equals(entry.getCasterId()) ? 1 : 0;
        int otherSameNameCasts =
                gameData.getSpellsCastThisGameByNameCount(controllerId, entry.getCard().getName()) - thisCast;

        if (castFromYourHand && otherSameNameCasts >= 1) {
            winGameEffectHandler.resolve(gameData, entry, new WinGameEffect());
            return;
        }

        // Otherwise: put the spell into its owner's library seventh from the top and gain 7 life.
        if (!entry.isCopy()) {
            List<Card> library = gameData.playerDecks.get(entry.getOwnerId());
            int position = Math.min(SEVENTH_FROM_TOP, library.size());
            // CR 608.2m: the spell leaves the stack now but keeps resolving.
            gameData.removeResolvingSpellFromStack(entry);
            library.add(position, entry.getPhysicalCard());
            entry.setSpellMovedDuringResolution(true);
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    " is put " + (position + 1) + " from the top of its owner's library."));
        }
        lifeSupport.applyGainLife(gameData, controllerId, 7, null, entry.getCard(), entry.getEntryType());
    }
}
