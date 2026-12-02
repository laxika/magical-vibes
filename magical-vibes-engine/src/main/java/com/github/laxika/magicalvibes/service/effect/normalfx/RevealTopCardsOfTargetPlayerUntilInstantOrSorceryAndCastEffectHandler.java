package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardsOfTargetPlayerUntilInstantOrSorceryAndCastEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves Strago and Relm's exile-until and free cast, whose cast creature spell gains haste and an end-step sacrifice. */
@Component
@RequiredArgsConstructor
public class RevealTopCardsOfTargetPlayerUntilInstantOrSorceryAndCastEffectHandler
        implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RevealTopCardsOfTargetPlayerUntilInstantOrSorceryAndCastEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var typedEffect = (RevealTopCardsOfTargetPlayerUntilInstantOrSorceryAndCastEffect) effect;
        UUID controllerId = entry.getControllerId();
        UUID targetPlayerId = entry.getTargetId();
        List<Card> deck = targetPlayerId == null ? null : gameData.playerDecks.get(targetPlayerId);
        if (deck == null || deck.isEmpty()) {
            return;
        }

        String controllerName = gameData.playerIdToName.get(controllerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);
        List<Card> exiled = new ArrayList<>();
        Card hit = null;
        while (!deck.isEmpty()) {
            Card card = deck.removeFirst();
            gameData.rulesEvents.separately(() -> gameData.addToExile(targetPlayerId, card, entry.getSourcePermanentId()));
            if (gameData.findExiledCard(card.getId()) == null) {
                continue;
            }
            exiled.add(card);
            gameLogService.append(gameData, GameLog.builder()
                    .text(targetName + " exiles ").card(card).text(" from the top of their library.")
                    .build());
            if (predicateEvaluationService.matchesCardPredicate(
                    card, typedEffect.predicate(), entry.getCard().getId(), gameData, controllerId,
                    entry.getSourcePermanentId(), null)) {
                hit = card;
                break;
            }
        }

        if (hit == null) {
            return;
        }

        String prompt = "You may cast " + hit.getName() + " without paying its mana cost.";
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(controllerId, List.of(hit))
                        .targetPlayerId(targetPlayerId)
                        .reveals(true)
                        .canFailToFind(true)
                        .sourceCards(exiled)
                        .restToExile(true)
                        .reorderRemainingToBottom(false)
                        .shuffleAfterSelection(false)
                        .grantHaste(typedEffect.grantHaste())
                        .sacrificeAtEndStep(typedEffect.sacrificeAtEndStep())
                        .prompt(prompt)
                        .destination(LibrarySearchDestination.CAST_WITHOUT_PAYING)
                        .build(),
                prompt,
                true));
        gameLogService.append(gameData, GameLog.builder()
                .text(controllerName + " may cast ").card(hit)
                .text(" without paying its mana cost.").build());
    }
}
