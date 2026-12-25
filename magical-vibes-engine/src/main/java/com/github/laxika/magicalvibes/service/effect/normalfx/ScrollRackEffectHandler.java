package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ScrollRackEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Begins Scroll Rack's hand-for-library-top swap: the controller picks any number of hand cards,
 * and the follow-up interaction chain moves that many cards off the library top into their hand and
 * puts the picked cards back on top in an order of their choosing. An empty hand resolves with no
 * prompt.
 */
@Component
@RequiredArgsConstructor
public class ScrollRackEffectHandler implements ChosenCardsEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ScrollRackEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> hand = gameData.playerHands.get(controllerId);
        if (hand == null || hand.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(hand.size(), controllerId, hand,
                GameText.plain("Choose any number of cards to exile face down and swap for the top of your library."),
                new CardChoiceContext.ForEffect(effect)));
    }

    /**
     * The chosen cards are exiled face down (firing exile-from-hand triggers once for the batch), that many cards are
     * moved from the top of the library into the hand (a move, not a draw, so no draw triggers or replacements, but
     * library-to-hand triggers fire), and the exiled cards go back on top in any order. A single exiled card has only
     * one legal order, so it goes straight back.
     */
    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        if (cards.isEmpty()) {
            return Epilogue.FINISH;
        }
        UUID playerId = player.getId();
        List<Card> hand = gameData.playerHands.get(playerId);
        List<Card> deck = gameData.playerDecks.get(playerId);
        gameData.rulesEvents.together(() -> {
            hand.removeAll(cards);
            // The cards are exiled face down until they go back on top of the library; they wait outside the exile
            // list, so the rules event log records the move itself ("put into exile from your hand").
            cards.forEach(card -> gameData.rulesEvents.arrived(card, playerId, Zone.EXILE));
            int moved = Math.min(cards.size(), deck.size());
            for (int i = 0; i < moved; i++) {
                gameData.addCardToHand(playerId, deck.removeFirst());
            }
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " sets aside " + cards.size()
                    + " card(s) from their hand and puts " + moved + " card(s) from the top of their library"
                    + " into their hand."));
            if (cards.size() == 1) {
                deck.addFirst(cards.getFirst());
            }
        });
        if (cards.size() == 1) {
            return Epilogue.FINISH;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(playerId, cards, false,
                playerId, "Put the set-aside cards on top of your library in any order."));
        return Epilogue.NEXT_PROMPT;
    }
}
