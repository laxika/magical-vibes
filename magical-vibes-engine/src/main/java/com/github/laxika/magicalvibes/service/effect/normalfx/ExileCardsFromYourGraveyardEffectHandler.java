package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromYourGraveyardEffect;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link ExileCardsFromYourGraveyardEffect}. Nothing is asked when it can't matter which cards go: all of them
 * do, or they share one name.
 */
@Component
@RequiredArgsConstructor
public class ExileCardsFromYourGraveyardEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final GraveyardService graveyardService;
    private final StateTriggerService stateTriggerService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileCardsFromYourGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID playerId = entry.getControllerId();
        int count = amountEvaluationService.evaluate(gameData, ((ExileCardsFromYourGraveyardEffect) effect).count(),
                AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot()));
        if (count <= 0) {
            return;
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        if (graveyard.size() > count && graveyard.stream().map(Card::getName).distinct().count() > 1) {
            gameData.graveyardTargetOperation.resolutionTimeExileOwnGraveyardResume = true;
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.MultiGraveyardChoice(
                    playerId, List.copyOf(graveyard), count, "Choose " + count + " card" + (count != 1 ? "s" : "")
                    + " from your graveyard to exile.", count));
            return;
        }
        graveyardService.exileCardsFromGraveyard(gameData, playerId, count);
        // A state trigger ("when there are no cards in your graveyard") triggers as soon as the state is true, even in
        // the middle of a resolution (CR 603.8).
        stateTriggerService.checkStateTriggers(gameData);
    }
}
