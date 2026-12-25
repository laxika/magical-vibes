package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SylvanLibraryDrawEffect;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link SylvanLibraryDrawEffect}: after the additional draws, the controller (via
 * {@link PendingInteraction.SylvanLibraryChoice}) chooses two cards in their hand drawn this turn;
 * for each they pay 4 life or put it on top of their library.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SylvanLibraryDrawEffectHandler implements NormalEffectHandlerBean {

    /** The life paid for each chosen card that isn't put on top of the library. */
    public static final int LIFE_PER_CARD = 4;

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SylvanLibraryDrawEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String sourceName = entry.getCard().getName();

        // Determine which cards still in hand were drawn this turn (hand order preserved).
        List<UUID> drawnThisTurn = LibraryHistory.drawnCardIds(gameData.turnHistory(), controllerId);
        List<Card> hand = gameData.playerHands.get(controllerId);
        List<UUID> pool = new ArrayList<>();
        if (hand != null) {
            for (Card card : hand) {
                if (drawnThisTurn.contains(card.getId()) && !pool.contains(card.getId())) {
                    pool.add(card.getId());
                }
            }
        }

        int resolveCount = Math.min(2, pool.size());
        if (resolveCount == 0) {
            log.info("Game {} - {} has no cards drawn this turn in hand ({})", gameData.id, controllerName, sourceName);
            return;
        }

        int payable = resolveCount;
        while (!ResolutionCostPaymentService.canPayLife(gameQueryService, gameData, controllerId,
                payable * LIFE_PER_CARD)) {
            payable--;
        }
        int minimumToTop = resolveCount - payable;

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.SylvanLibraryChoice(controllerId, pool, minimumToTop, resolveCount));

        log.info("Game {} - Awaiting {} to resolve {} card(s) for {} (pool of {})",
                gameData.id, controllerName, resolveCount, sourceName, pool.size());
    }
}
