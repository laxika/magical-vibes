package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.LookAtTopXCardsPermanentsToBattlefieldRestToGraveyardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LookAtTopXCardsPermanentsToBattlefieldRestToGraveyardEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    private final AmountEvaluationService amountEvaluationService;
    private final CardRevealService cardRevealService;
    @Autowired
    @Lazy
    private GraveyardService graveyardService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTopXCardsPermanentsToBattlefieldRestToGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        LookAtTopXCardsPermanentsToBattlefieldRestToGraveyardEffect e = (LookAtTopXCardsPermanentsToBattlefieldRestToGraveyardEffect) effect;

        UUID controllerId = entry.getControllerId();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);
        int xValue = amountEvaluationService.evaluate(gameData, e.count(),
                AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot()));
        boolean toBottomRandom = e.remainingToBottomRandom();

        int count = Math.min(xValue, deck.size());
        if (count <= 0) {
            
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard()).text(": " + playerName + (deck.isEmpty() ? "'s library is empty." : toBottomRandom ? " reveals 0 cards (0 damage dealt)." : e.reveals() ? " reveals 0 cards (X is 0)." : " looks at 0 cards (X is 0).")).build());
            return;
        }

        List<Card> revealedCards = LibraryRevealSupport.takeTopCards(deck, count);

        String logMsg = e.reveals()
                ? playerName + " reveals the top " + LibraryRevealSupport.pluralCards(count) + " of their library."
                : playerName + " looks at the top " + LibraryRevealSupport.pluralCards(count) + " of their library.";
        gameLogService.append(gameData, GameLog.text(logMsg));

        // Filter eligible cards using predicates
        List<Card> eligibleCards = new ArrayList<>();
        for (Card card : revealedCards) {
            if (e.alwaysEligiblePredicate() != null
                    && predicateEvaluationService.matchesCardPredicate(card, e.alwaysEligiblePredicate(), null, gameData, controllerId)) {
                eligibleCards.add(card);
            } else if (e.mvCappedEligiblePredicate() != null
                    && gameData.manaValueOf(card) <= xValue
                    && predicateEvaluationService.matchesCardPredicate(card, e.mvCappedEligiblePredicate(), null, gameData)) {
                eligibleCards.add(card);
            }
        }

        if (eligibleCards.isEmpty()) {
            if (toBottomRandom) {
                // No eligible cards — put all on bottom in random order
                if (!e.reveals()) {
                    cardRevealService.showLookedAt(gameData, controllerId, revealedCards);
                }
                Collections.shuffle(revealedCards);
                deck.addAll(revealedCards);
                String noEligibleLog = playerName + " finds no eligible cards. All cards are put on the bottom of their library in a random order.";
                gameLogService.append(gameData, GameLog.text(noEligibleLog));
            } else {
                // No eligible cards — put all into graveyard
                for (Card card : revealedCards) {
                    graveyardService.addCardToGraveyard(gameData, controllerId, card, Zone.LIBRARY);
                }
                String noEligibleLog = playerName + " finds no eligible cards. All cards are put into their graveyard.";
                gameLogService.append(gameData, GameLog.text(noEligibleLog));
            }
            return;
        }

        // Set up player choice for selecting cards to put onto battlefield
        String prompt = toBottomRandom
                ? "Choose any number of eligible cards to put onto the battlefield. The rest go to the bottom of your library in a random order."
                : "Choose any number of eligible cards to put onto the battlefield. The rest go to your graveyard.";
        List<UUID> cardIds = eligibleCards.stream().map(Card::getId).toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryRevealChoice(
                controllerId, revealedCards, cardIds, 0, eligibleCards.size(), prompt,
                PendingInteraction.LibraryRevealChoice.OntoBattlefield.andRest(
                        toBottomRandom ? LookDestination.BOTTOM_OF_LIBRARY_RANDOM : LookDestination.GRAVEYARD)));

        log.info("Game {} - {} resolving {} with X={}, {} revealed, {} eligible",
                gameData.id, playerName, entry.getCard().getName(), xValue, count, eligibleCards.size());
    
    }
}
