package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.DredgeEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Shared draw-replacement and resolution flow for cards with dredge. */
@Component
@RequiredArgsConstructor
public class DredgeSupport {

    private static final String KEY = "Dredge:";

    private final GraveyardService graveyardService;
    private final GameQueryService gameQueryService;
    private final ObjectProvider<PermanentRemovalService> permanentRemovalServiceProvider;
    private final GameLogService gameLogService;
    private final ObjectProvider<InputCompletionService> inputCompletionServiceProvider;
    private final ObjectProvider<DrawService> drawServiceProvider;
    private final ObjectProvider<InteractionHandlerRegistry> interactionHandlerRegistryProvider;

    /**
     * The cards in the drawing player's graveyard whose dredge could replace {@code draw}: dredge N only while their
     * library has at least N cards (CR 702.52a, 702.52b).
     */
    public List<Card> dredgeCards(GameData gameData, DrawEvent draw) {
        int librarySize = gameData.playerDecks.getOrDefault(draw.playerId(), List.of()).size();
        return gameData.playerGraveyards.getOrDefault(draw.playerId(), List.of()).stream()
                .filter(card -> dredgeEffect(gameData, card)
                        .map(effect -> effect.millCount() <= librarySize)
                        .orElse(false))
                .filter(card -> !draw.spent(key(card)))
                .toList();
    }

    /** Identifies {@code card}'s dredge among the replacements of a draw. */
    public static String key(Card card) {
        return KEY + card.getId();
    }

    public static boolean isKey(String key) {
        return key.startsWith(KEY);
    }

    /** The N of {@code card}'s dredge N, or 0 when it has no dredge where it is. */
    public int dredgeCount(GameData gameData, Card card) {
        return dredgeEffect(gameData, card).map(DredgeEffect::millCount).orElse(0);
    }

    /** Asks the drawing player whether the dredge of one of their cards replaces {@code draw}. */
    public void offer(GameData gameData, DrawEvent draw) {
        List<Card> graveyard = gameData.playerGraveyards.get(draw.playerId());
        interactionHandlerRegistryProvider.getObject().begin(gameData, PendingInteraction.GraveyardChoice
                .builder(draw.playerId(), dredgeCards(gameData, draw).stream().map(graveyard::indexOf).toList(),
                        GraveyardChoiceDestination.DREDGE, "Choose a card to dredge, or decline.")
                .draw(draw)
                .build());
    }

    /** The answer to dredge offered for {@code draw}: the graveyard position of the card, or -1 to draw instead. */
    public void handleChoice(GameData gameData, Player player, DrawEvent draw, int cardIndex) {
        UUID playerId = player.getId();
        if (cardIndex == -1) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(playerId) + " declines to dredge."));
            DrawEvent declined = draw;
            for (Card card : dredgeCards(gameData, draw)) {
                declined = declined.declining(key(card));
            }
            drawServiceProvider.getObject().draw(gameData, declined);
        } else {
            dredge(gameData, playerId, gameData.playerGraveyards.get(playerId).get(cardIndex));
        }
        inputCompletionServiceProvider.getObject().processMayAbilitiesThenAutoPassPreservingPriority(gameData);
    }

    /** Applies {@code card}'s dredge to {@code playerId}'s draw: mills N cards and returns it to their hand instead. */
    public void dredge(GameData gameData, UUID playerId, Card card) {
        DredgeEffect effect = dredgeEffect(gameData, card)
                .orElseThrow(() -> new IllegalStateException("Selected card cannot dredge"));

        graveyardService.resolveMillPlayer(gameData, playerId, effect.millCount());
        permanentRemovalServiceProvider.getObject().removeCardFromGraveyardById(gameData, card.getId());
        permanentRemovalServiceProvider.getObject().addCardToHandFromGraveyard(
                gameData, playerId, playerId, card);
        gameLogService.append(gameData, GameLog.textCardText(
                gameData.playerIdToName.get(playerId) + " returns ", card, " to hand with dredge."));
    }

    private Optional<DredgeEffect> dredgeEffect(GameData gameData, Card card) {
        return gameQueryService.getEffectiveGraveyardStaticEffects(gameData, card).stream()
                .filter(DredgeEffect.class::isInstance)
                .map(DredgeEffect.class::cast)
                .findFirst();
    }
}
