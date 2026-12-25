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
import com.github.laxika.magicalvibes.model.effect.PutTwoOpponentOwnedExiledCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PutTwoOpponentOwnedExiledCardsIntoGraveyardEffectHandler
        implements ChosenCardsEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final OpponentsExiledCardsSupport opponentsExiledCardsSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutTwoOpponentOwnedExiledCardsIntoGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        entry.setEventValue(0);
        List<Card> offered = OpponentsExiledCardsSupport.offer(gameData, controllerId, 2);
        if (offered.size() >= 2) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(controllerId, offered,
                    SelectionCount.exactlyOrNone(2),
                    GameText.plain("You may put two cards your opponents own from exile into their owners' graveyards."),
                    new CardChoiceContext.ForEffect(effect)));
        }
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        entry.setEventValue(cards.size());
        if (cards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(player.getUsername()
                    + " chooses not to put two opponent-owned exiled cards into their owners' graveyards."));
        } else {
            opponentsExiledCardsSupport.putIntoGraveyards(gameData, player, cards.stream().map(Card::getId).toList());
        }
        return Epilogue.FINISH;
    }
}
