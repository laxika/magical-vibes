package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsAndMayCastOnePerCardTypeEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Exiles the top cards, lets the controller cast one spell of each nonland card type from among them for the rest of
 * the turn and asks which land card, if any, is put onto the battlefield.
 */
@Component
@RequiredArgsConstructor
public class ExileTopCardsAndMayCastOnePerCardTypeEffectHandler implements NormalEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTopCardsAndMayCastOnePerCardTypeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        int count = Math.max(0, ((ExileTopCardsAndMayCastOnePerCardTypeEffect) effect).count());
        if (count == 0) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            return;
        }

        List<UUID> exiledCardIds = new ArrayList<>();
        String playerName = gameData.playerIdToName.get(controllerId);
        for (int i = 0; i < count && !deck.isEmpty(); i++) {
            Card card = deck.removeFirst();
            gameData.addToExile(controllerId, card);
            exiledCardIds.add(card.getId());
            gameLogService.append(gameData, GameLog.builder()
                    .text(playerName + " exiles ")
                    .card(card)
                    .text(" from the top of their library.")
                    .build());
        }

        UUID groupId = UUID.randomUUID();
        gameData.registerExileSpellTypePermissionGroup(groupId);
        List<Card> lands = new ArrayList<>();
        for (Card card : gameData.exiledCards(exiledCardIds)) {
            if (card.hasType(CardType.LAND)) {
                lands.add(card);
            }
            // A land card with an Adventure may be cast as that spell, but not played (CR 716.3a, 305.9).
            if (CastingPermissionService.castPermissionReaches(card)) {
                gameData.grantExilePlayPermission(card.getId(), controllerId, Duration.UNTIL_END_OF_TURN);
                gameData.updateExilePlayPermission(card.getId(), permission -> CastingPermissionService
                        .castOnly(card, permission).withWithoutPayingManaCost(true).withGroupId(groupId));
            }
        }
        gameData.exilePlayPermissionGroupUsesRemaining.put(groupId, CardType.values().length);
        if (!lands.isEmpty()) {
            interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(1, controllerId, lands,
                    GameText.plain("You may put a land card from among the exiled cards onto the battlefield."),
                    new CardChoiceContext.PutOntoBattlefield()));
        }
    }
}
