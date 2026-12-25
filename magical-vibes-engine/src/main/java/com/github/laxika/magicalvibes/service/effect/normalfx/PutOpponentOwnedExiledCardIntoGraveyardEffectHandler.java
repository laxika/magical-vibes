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
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardEffect;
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
public class PutOpponentOwnedExiledCardIntoGraveyardEffectHandler
        implements ChosenCardsEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final OpponentsExiledCardsSupport opponentsExiledCardsSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutOpponentOwnedExiledCardIntoGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        entry.setEventValue(0);
        List<Card> offered = OpponentsExiledCardsSupport.offer(gameData, controllerId, 1);
        if (!offered.isEmpty()) {
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(controllerId, offered,
                    SelectionCount.upTo(1),
                    GameText.plain("You may put a card an opponent owns from exile into that player's graveyard."),
                    new CardChoiceContext.ForEffect(effect)));
        }
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        entry.setEventValue(cards.size());
        if (cards.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(player.getUsername()
                    + " chooses not to put an opponent-owned exiled card into its owner's graveyard."));
        } else {
            opponentsExiledCardsSupport.putIntoGraveyards(gameData, player, cards.stream().map(Card::getId).toList());
        }
        return Epilogue.FINISH;
    }
}
