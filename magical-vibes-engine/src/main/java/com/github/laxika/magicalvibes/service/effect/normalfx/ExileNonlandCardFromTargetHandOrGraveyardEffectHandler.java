package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileNonlandCardFromTargetHandOrGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ExileNonlandCardFromTargetHandOrGraveyardEffectHandler
        implements ChosenCardsEffectHandlerBean {

    private final CardRevealService cardRevealService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ExileService exileService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileNonlandCardFromTargetHandOrGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ExileNonlandCardFromTargetHandOrGraveyardEffect exileEffect =
                (ExileNonlandCardFromTargetHandOrGraveyardEffect) effect;
        if (entry.getTargetId() == null) {
            return;
        }

        UUID targetPlayerId = entry.getTargetId();
        List<Card> hand = gameData.playerHands.getOrDefault(targetPlayerId, List.of());
        List<Card> matchingHandCards = matchingCards(hand, exileEffect.handFilter(), gameData, targetPlayerId);
        if (exileEffect.revealMatchingHand()) {
            cardRevealService.revealMatchingHandCardsToAllPlayers(gameData, targetPlayerId, matchingHandCards);
        } else {
            cardRevealService.revealHandToAllPlayers(gameData, targetPlayerId);
        }

        List<Card> candidates = new ArrayList<>();
        candidates.addAll(matchingHandCards);
        if (!exileEffect.handOnly()) {
            candidates.addAll(matchingCards(
                    gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()),
                    exileEffect.graveyardFilter(), gameData, targetPlayerId));
        }
        if (candidates.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.CardPick.one(entry.getControllerId(), candidates,
                        GameText.plain("Choose a card from that player's hand or graveyard to exile."),
                        new CardChoiceContext.ForEffect(exileEffect)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        ExileNonlandCardFromTargetHandOrGraveyardEffect exileEffect =
                (ExileNonlandCardFromTargetHandOrGraveyardEffect) effect;
        UUID ownerId = entry.getTargetId();
        UUID chooserId = player.getId();
        Card chosen = cards.getFirst();
        boolean fromHand = gameData.playerHands.getOrDefault(ownerId, List.of()).contains(chosen);
        if (fromHand) {
            gameData.playerHands.get(ownerId).remove(chosen);
        } else {
            permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, chosen.getId());
        }
        exileService.exileCard(gameData, ownerId, chosen);
        if (exileEffect.grantPlayPermission()) {
            gameData.grantExilePlayPermission(chosen.getId(), chooserId, Duration.PERMANENT);
            gameData.updateExilePlayPermission(chosen.getId(),
                    granted -> CastingPermissionService.castOnly(chosen, granted));
            gameData.updateExilePlayPermission(chosen.getId(), granted -> granted.withManaSpending(
                    AnyManaSpending.of(true, exileEffect.manaAsThoughAnyColor())));
        }
        gameLogService.append(gameData, GameLog.textCardText(gameData.playerIdToName.get(chooserId) + " exiles ",
                chosen, " from an opponent's " + (fromHand ? "hand" : "graveyard") + "."));
        return Epilogue.FINISH;
    }

    private List<Card> matchingCards(List<Card> cards, CardPredicate filter,
                                     GameData gameData, UUID cardOwnerId) {
        return cards.stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, filter, null, gameData, cardOwnerId))
                .toList();
    }
}
