package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SylvanLibraryDrawEffect;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link SylvanLibraryDrawEffect}: after the additional draws, the controller chooses two cards in their
 * hand drawn this turn; for each they pay 4 life or put it on top of their library.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SylvanLibraryDrawEffectHandler implements ChosenCardsEffectHandlerBean {

    /** The life paid for each chosen card that isn't put on top of the library. */
    private static final int LIFE_PER_CARD = 4;
    /** How many of the cards drawn this turn are chosen. */
    private static final int CARDS_CHOSEN = 2;

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LifeSupport lifeSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SylvanLibraryDrawEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String sourceName = entry.getCard().getName();

        List<Card> pool = drawnThisTurnInHand(gameData, controllerId);
        int resolveCount = Math.min(CARDS_CHOSEN, pool.size());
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

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(controllerId, pool,
                SelectionCount.atLeast(minimumToTop, resolveCount), GameText.plain("Choose "
                + (minimumToTop == 0 ? "up to " : minimumToTop == resolveCount ? "" : minimumToTop + " to ")
                + resolveCount + " card(s) drawn this turn to put on top of your library. You pay 4 life for each of the "
                + resolveCount + " you don't put back."), new CardChoiceContext.ForEffect(effect)));

        log.info("Game {} - Awaiting {} to resolve {} card(s) for {} (pool of {})",
                gameData.id, controllerName, resolveCount, sourceName, pool.size());
    }

    /** Paying life is losing it (CR 119.4), and what a loss kills is asked about before any card moves (CR 616.1). */
    @Override
    public boolean killsBeforeChangingAnything() {
        return true;
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        UUID playerId = player.getId();
        int payments = Math.min(CARDS_CHOSEN, drawnThisTurnInHand(gameData, playerId).size()) - cards.size();
        lifeSupport.askBeforeRepeatedLifeLossesThatFollowAChange(gameData, playerId, LIFE_PER_CARD,
                canPayForACard(gameData, playerId) ? payments : 0);

        // The first card chosen ends up nearest the top.
        gameData.playerHands.get(playerId).removeAll(cards);
        gameData.playerDecks.get(playerId).addAll(0, cards);
        String playerName = gameData.playerIdToName.get(playerId);
        if (!cards.isEmpty()) {
            // From one hidden zone to another (CR 400.2): the log tells how many cards, not which.
            gameLogService.append(gameData, GameLog.text(playerName + " puts " + cards.size()
                    + " card(s) on top of their library (Sylvan Library)."));
        }

        // A payment that costs more life than it takes can leave too little for the next one: that card goes on top
        // instead.
        for (int i = 0; i < payments; i++) {
            if (canPayForACard(gameData, playerId)) {
                lifeSupport.applyLifePayment(gameData, playerId, LIFE_PER_CARD, "Sylvan Library");
                continue;
            }
            List<Card> left = drawnThisTurnInHand(gameData, playerId);
            if (!left.isEmpty()) {
                Card forced = left.getFirst();
                gameData.playerHands.get(playerId).remove(forced);
                gameData.playerDecks.get(playerId).addFirst(forced);
                gameLogService.append(gameData, GameLog.text(playerName
                        + " can't pay 4 life and puts a card on top of their library (Sylvan Library)."));
            }
        }
        return Epilogue.FINISH;
    }

    private boolean canPayForACard(GameData gameData, UUID playerId) {
        return ResolutionCostPaymentService.canPayLife(gameQueryService, gameData, playerId, LIFE_PER_CARD);
    }

    /** The cards in {@code playerId}'s hand that they drew this turn, in hand order. */
    private static List<Card> drawnThisTurnInHand(GameData gameData, UUID playerId) {
        List<UUID> drawnThisTurn = LibraryHistory.drawnCardIds(gameData.turnHistory(), playerId);
        return gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .filter(card -> drawnThisTurn.contains(card.getId())).toList();
    }
}
