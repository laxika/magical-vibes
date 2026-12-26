package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PlaceClashCardsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link PlaceClashCardsEffect}: each clashing player, in APNAP order, decides whether the
 * card they revealed goes to the bottom of their library, then every card moves at the same time
 * (CR 701.30c). The revealed cards stay on top of their libraries while players decide. Each
 * decision is a one-card top/bottom {@link PendingInteraction.Scry} prompt, whose answer
 * ({@link PlayersAsked.Cards}: the card, or none to leave it on top) the entry keeps.
 */
@Component
@RequiredArgsConstructor
public class PlaceClashCardsEffectHandler implements NormalEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PlaceClashCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        int index = entry.getResolvingEffectIndex();
        PlayersAsked asked = entry.playersAsked(index);
        asked = asked == null ? PlayersAsked.asking(index, ((PlaceClashCardsEffect) effect).clashingPlayerIds())
                : asked.among(gameData.playerIds);
        for (; asked.current() != null; asked = asked.skipped()) {
            UUID playerId = asked.current();
            List<Card> deck = gameData.playerDecks.getOrDefault(playerId, List.of());
            if (!deck.isEmpty()) {
                entry.setProgress(asked);
                interactionHandlerRegistry.begin(gameData,
                        new PendingInteraction.Scry(playerId, List.of(deck.getFirst()), false, playerId, false));
                gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId)
                        + " chooses whether to put the revealed card on the top or bottom of their library."));
                return;
            }
        }

        entry.endProgress(index);
        gameData.rerunCurrentEffectAfterInteraction = false;
        List<PlayersAsked.Cards> placements = asked.answers(PlayersAsked.Cards.class);
        for (PlayersAsked.Cards placement : placements) {
            List<Card> deck = gameData.playerDecks.get(placement.playerId());
            deck.stream()
                    .filter(card -> placement.cardIds().contains(card.getId()))
                    .findFirst()
                    .ifPresent(card -> {
                        deck.remove(card);
                        deck.add(card);
                    });
        }
        for (PlayersAsked.Cards placement : placements) {
            gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(placement.playerId())
                    + " puts the revealed card on the " + (placement.cardIds().isEmpty() ? "top" : "bottom")
                    + " of their library."));
        }
    }

    /** The clashing players in APNAP order (CR 101.4): the active player decides first. */
    public static List<UUID> apnapOrder(GameData gameData, UUID controllerId, UUID opponentId) {
        if (opponentId == null) {
            return List.of(controllerId);
        }
        return opponentId.equals(gameData.activePlayerId)
                ? List.of(opponentId, controllerId)
                : List.of(controllerId, opponentId);
    }
}
