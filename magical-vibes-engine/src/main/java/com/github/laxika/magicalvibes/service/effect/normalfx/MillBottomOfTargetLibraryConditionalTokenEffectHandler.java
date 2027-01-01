package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MillBottomOfTargetLibraryConditionalTokenEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MillBottomOfTargetLibraryConditionalTokenEffectHandler implements NormalEffectHandlerBean {

    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;
    private final PermanentControlSupport permanentControlSupport;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MillBottomOfTargetLibraryConditionalTokenEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (MillBottomOfTargetLibraryConditionalTokenEffect) effect;
        UUID targetPlayerId = entry.getTargetId();
        List<Card> deck = gameData.playerDecks.get(targetPlayerId);
        String targetPlayerName = gameData.playerIdToName.get(targetPlayerId);
        String sourceName = entry.getCard().getName();

        if (deck.isEmpty()) {
            String logEntry = targetPlayerName + "'s library is empty — " + sourceName + "'s ability does nothing.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} ability: {}'s library is empty", gameData.id, sourceName, targetPlayerName);
            return;
        }

        Card bottomCard = deck.removeLast();
        graveyardService.addCardToGraveyard(gameData, targetPlayerId, bottomCard, Zone.LIBRARY);

        gameLogService.append(gameData, GameLog.textCardText(targetPlayerName + " puts " , bottomCard, " from the bottom of their library into their graveyard."));
        log.info("Game {} - {} ability: {} puts {} from bottom of library into graveyard",
                gameData.id, sourceName, targetPlayerName, bottomCard.getName());

        if (gameQueryService.cardHasType(bottomCard, e.conditionType(), gameData)) {
            CreateTokenEffect tokenEffect = CreateTokenEffect.creature(
                    e.tokenName(), e.tokenPower(), e.tokenToughness(), e.tokenColor(),
                    e.tokenSubtypes().toArray(CardSubtype[]::new));
            permanentControlSupport.applyCreateToken(
                    gameData, entry.getControllerId(), tokenEffect, entry.getCard().getSetCode()
            );
        }
    }
}
