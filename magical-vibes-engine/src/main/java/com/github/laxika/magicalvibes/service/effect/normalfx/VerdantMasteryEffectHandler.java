package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.VerdantMasteryEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class VerdantMasteryEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final LibrarySearchSupport librarySearchSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return VerdantMasteryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        VerdantMasteryEffect verdantMastery = (VerdantMasteryEffect) effect;
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) {
            return;
        }
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            return;
        }

        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                    + " searches their library but it is empty. Library is shuffled.");
            return;
        }

        List<Card> searchableCards = begun.searchableCards(gameData).stream()
                .filter(card -> isBasicLand(card, gameData, controllerId))
                .toList();
        if (searchableCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                    + " searches their library but finds no basic land cards. Library is shuffled.");
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.VerdantMasterySearchChoice(
                        controllerId, searchableCards, verdantMastery.alternateCost(),
                        librarySearchSupport.oppositionAgentControllerId(gameData, controllerId)));
        gameLogService.append(gameData, GameLog.text(
                gameData.playerIdToName.get(controllerId)
                        + " searches their library for up to four basic land cards."));
    }

    private boolean isBasicLand(Card card, GameData gameData, UUID cardOwnerId) {
        return card.hasType(CardType.LAND)
                && gameQueryService.cardHasSupertype(card, CardSupertype.BASIC, gameData, cardOwnerId);
    }
}
