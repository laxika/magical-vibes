package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardMayRevealForManaAndPutIntoHandEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class LookAtTopCardMayRevealForManaAndPutIntoHandEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTopCardMayRevealForManaAndPutIntoHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LookAtTopCardMayRevealForManaAndPutIntoHandEffect e =
                (LookAtTopCardMayRevealForManaAndPutIntoHandEffect) effect;
        if (e.stage() != LookAtTopCardMayRevealForManaAndPutIntoHandEffect.Stage.LOOK) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(controllerId) + "'s library is empty ("
                            + entry.getCard().getName() + ")."));
            return;
        }

        Card topCard = deck.getFirst();
        gameLogService.append(gameData, GameLog.text(
                gameData.playerIdToName.get(controllerId) + " looks at the top card of their library ("
                        + entry.getCard().getName() + ")."));

        List<ManaColor> colors = coloredManaColors(gameData, topCard);
        ManaCost topCardCost = gameData.combinedManaCostOf(topCard);
        int coloredSymbols = topCardCost == null
                ? 0
                : topCardCost.countSymbolsOfAnyColor(Set.copyOf(ManaColor.COLORS));
        if (coloredSymbols < 3) {
            putTopCardIntoHand(gameData, controllerId, entry.getCard().getName());
            return;
        }

        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                entry.getCard(),
                controllerId,
                List.of(e.withMayRevealStage(colors)),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — Reveal the top card and add three mana?")
                        .build()));
        log.info("Game {} - {} may reveal {} for mana via {}",
                gameData.id, gameData.playerIdToName.get(controllerId), topCard.getName(), entry.getCard().getName());
    }

    private List<ManaColor> coloredManaColors(GameData gameData, Card card) {
        return ManaColor.COLORS.stream()
                .filter(color -> gameQueryService.getEffectiveCardColors(gameData, card).stream()
                        .anyMatch(cardColor -> cardColor.name().equals(color.name())))
                .toList();
    }

    private void putTopCardIntoHand(GameData gameData, UUID playerId, String sourceName) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        if (deck == null || deck.isEmpty()) {
            return;
        }
        Card topCard = deck.removeFirst();
        gameData.addCardToHand(playerId, topCard);
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(playerId) + " puts the top card of their library into their hand ("
                        + sourceName + ").")
                .build());
    }
}
