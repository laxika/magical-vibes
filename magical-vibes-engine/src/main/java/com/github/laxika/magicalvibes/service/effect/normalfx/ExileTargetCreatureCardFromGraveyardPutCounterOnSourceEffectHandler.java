package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves the single atomic graveyard exile and source-counter effect.
 */
@Component
@RequiredArgsConstructor
public class ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    /** Marks cards exiled by this activated ability so other linked abilities of the source don't count them. */

    private final GraveyardReturnSupport graveyardReturnSupport;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        String abilityLink = ((ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffect) effect).abilityLink();
        UUID targetCardId = entry.getTargetCardIds() == null || entry.getTargetCardIds().isEmpty()
                ? entry.getTargetId() : entry.getTargetCardIds().getFirst();
        Card targetCard = targetCardId == null
                ? null : gameQueryService.findCardInGraveyardById(gameData, targetCardId);
        if (targetCard == null || !gameQueryService.cardHasType(targetCard, CardType.CREATURE, gameData)) {
            gameLogService.append(gameData,
                    GameLog.text(entry.getDescription() + " fizzles (target is no longer a creature card in a graveyard)."));
            return;
        }

        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (!graveyardReturnSupport.exileCardFromAnyGraveyard(
                gameData, targetCardId, targetCard, sourcePermanentId)) {
            gameLogService.append(gameData,
                    GameLog.text(entry.getDescription() + " fizzles (target no longer in a graveyard)."));
            return;
        }
        synchronized (gameData.exiledCards) {
            gameData.exiledCards.replaceAll(exiled -> exiled.card().getId().equals(targetCardId)
                    ? exiled.withAbilityLink(abilityLink)
                    : exiled);
        }

        String playerName = gameData.playerIdToName.get(entry.getControllerId());
        gameLogService.append(gameData,
                GameLog.textCardText(playerName + " exiles ", targetCard, " from a graveyard."));

        if (sourcePermanentId != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
            if (source != null) {
                simultaneousCounterSupport.putOn(gameData, entry, source, CounterType.PLUS_ONE_PLUS_ONE, 1);
            }
        }
    }
}
