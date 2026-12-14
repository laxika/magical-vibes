package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsDistributeEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.interaction.LookedAtCardsDistributionInteractionHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link LookAtTopCardsDistributeEffect}: takes the top cards, one for each destination, and asks the
 * controller which goes where ({@link PendingInteraction.LookedAtCardsDistribution}). With fewer cards than
 * destinations only the first destinations are offered, in order; a single card goes to the first destination
 * unasked. With an {@code EXILE} destination it begins the {@link StepKind#EXILE} step as nothing first, and the
 * card is added as it is exiled.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LookAtTopCardsDistributeEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LibraryRevealSupport libraryRevealSupport;
    private final LookedAtCardsDistributionInteractionHandler distributionHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTopCardsDistributeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LookAtTopCardsDistributeEffect e = (LookAtTopCardsDistributeEffect) effect;
        if (e.destinations().contains(LookDestination.EXILE)) {
            entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        }
        LibraryRevealSupport.TopCardsResult result =
                libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, e.lookCount());
        if (result == null) {
            return;
        }
        UUID controllerId = result.controllerId();
        List<Card> topCards = result.topCards();
        List<LookDestination> destinations = e.destinations().subList(0, topCards.size());
        gameLogService.append(gameData, GameLog.text(result.playerName() + " looks at the top "
                + (topCards.size() == 1 ? "card" : LibraryRevealSupport.pluralCards(topCards.size()))
                + " of their library."));

        if (topCards.size() == 1) {
            distributionHandler.distribute(gameData, controllerId, topCards, destinations, entry);
            return;
        }
        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.LookedAtCardsDistribution(controllerId, topCards, destinations));
        log.info("Game {} - {} resolving {} with {} cards", gameData.id, result.playerName(),
                entry.getCard().getName(), topCards.size());
    }
}
