package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileUntilNonlandToHandRepeatIfHighMVEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.UUID;
import java.util.List;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExileUntilNonlandToHandRepeatIfHighMVEffectHandler implements NormalEffectHandlerBean {

    private final DamageSupport damageSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileUntilNonlandToHandRepeatIfHighMVEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileUntilNonlandToHandRepeatIfHighMVEffect) effect;

        UUID controllerId = entry.getControllerId();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);
        String sourceName = entry.getCard().getName();

        int cardsToHand = 0;
        boolean repeat = true;

        while (repeat) {
            repeat = false;

            if (deck.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(playerName + "'s library is empty (" + sourceName + ")."));
                break;
            }

            // Exile cards until a nonland card is found
            boolean foundNonland = false;
            while (!deck.isEmpty()) {
                Card card = deck.removeFirst();

                if (card.hasType(CardType.LAND)) {
                    gameData.rulesEvents.separately(() -> gameData.addToExile(controllerId, card));
                    gameLogService.append(gameData, GameLog.builder().text(playerName + " exiles ").card(card).text(" (land) (" + sourceName + ").").build());
                } else {
                    // Nonland card — exiled first (exile triggers see it), then put into hand
                    gameData.rulesEvents.separately(() -> gameData.addToExile(controllerId, card));
                    if (!gameData.removeFromExile(card.getId())) {
                        // An exile replacement kept the card out of exile, so it is not moved to hand.
                        foundNonland = true;
                        break;
                    }
                    gameData.addCardToHand(controllerId, card);
                    cardsToHand++;
                    int manaValue = gameData.manaValueOf(card);
                    gameLogService.append(gameData, GameLog.builder().text(playerName + " exiles ").card(card).text(" (mana value " + manaValue + ") and puts it into their hand (" + sourceName + ").").build());

                    if (manaValue >= e.manaValueThreshold()) {
                        gameLogService.append(gameData, GameLog.builder().card(card).text(" has mana value " + manaValue + " or greater — repeating the process.").build());
                        repeat = true;
                    }
                    foundNonland = true;
                    break;
                }
            }

            if (!foundNonland && deck.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(playerName + "'s library is empty — no nonland card found (" + sourceName + ")."));
            }
        }

        // Deal damage to controller for each card put into hand (all at once per ruling)
        if (cardsToHand > 0) {
            int totalDamage = cardsToHand * e.damagePerCard();
            if (gameQueryService.isDamageFromStackEntryPrevented(gameData, entry)) {
                gameLogService.append(gameData, GameLog.text(sourceName + "'s damage to " + playerName + " is prevented."));
            } else {
                int rawDamage = totalDamage;
                damageSupport.dealDamageToPlayer(gameData, entry, controllerId, rawDamage);
                gameLogService.append(gameData, GameLog.text(sourceName + " deals " + rawDamage + " damage to " + playerName
                                + " (" + cardsToHand + " card" + (cardsToHand > 1 ? "s" : "") + " put into hand)."));
            }

            gameOutcomeService.checkWinCondition(gameData);
        }

        log.info("Game {} - {} resolved {} ETB: {} cards to hand",
                gameData.id, playerName, sourceName, cardsToHand);
    
    }
}
