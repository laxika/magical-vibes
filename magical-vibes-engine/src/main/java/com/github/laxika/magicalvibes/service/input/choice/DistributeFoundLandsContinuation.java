package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Lands a player searched for and revealed are put onto the battlefield tapped, one of them under an opponent's control
 * where the instruction says so and up to two under their own; the rest go to their hand and they shuffle.
 */
@Component
@RequiredArgsConstructor
public class DistributeFoundLandsContinuation
        implements CardChoiceContinuation<CardChoiceContext.DistributeFoundLands> {

    private static final int OWN_LANDS = 2;

    private final BattlefieldEntryService battlefieldEntryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Set<Class<? extends CardChoiceContext.DistributeFoundLands>> contextTypes() {
        return Set.of(CardChoiceContext.DistributeFoundLands.class);
    }

    /**
     * Distributes {@code lands}, taken out of {@code playerId}'s library, asking which goes where as long as there is a
     * choice; {@code opponentId} is {@code null} when no opponent gets one.
     */
    public Epilogue distribute(GameData gameData, UUID playerId, UUID opponentId, List<Card> lands) {
        if (opponentId == null) {
            return putOwnLands(gameData, playerId, null, null, lands);
        }
        return ask(gameData, playerId, 1,
                "Choose one basic land card to put onto the battlefield tapped under an opponent's control.",
                new CardChoiceContext.DistributeFoundLands(opponentId, null, lands));
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.DistributeFoundLands context,
                          List<Card> cards) {
        List<Card> rest = context.lands().stream().filter(card -> !cards.contains(card)).toList();
        if (context.opponentId() != null && context.opponentLand() == null) {
            return putOwnLands(gameData, player.getId(), context.opponentId(), cards.getFirst(), rest);
        }
        return finish(gameData, player.getId(), context.opponentId(), context.opponentLand(), cards, rest);
    }

    private Epilogue putOwnLands(GameData gameData, UUID playerId, UUID opponentId, Card opponentLand,
                                 List<Card> lands) {
        if (lands.size() <= OWN_LANDS) {
            return finish(gameData, playerId, opponentId, opponentLand, lands, List.of());
        }
        return ask(gameData, playerId, OWN_LANDS,
                "Choose two basic land cards to put onto the battlefield tapped under your control.",
                new CardChoiceContext.DistributeFoundLands(opponentId, opponentLand, lands));
    }

    private Epilogue ask(GameData gameData, UUID playerId, int count, String prompt,
                         CardChoiceContext.DistributeFoundLands context) {
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(playerId, context.lands(),
                SelectionCount.exactly(count), GameText.plain(prompt), context));
        return Epilogue.NEXT_PROMPT;
    }

    private Epilogue finish(GameData gameData, UUID playerId, UUID opponentId, Card opponentLand,
                            List<Card> ownLands, List<Card> handCards) {
        if (opponentLand != null) {
            putOntoBattlefield(gameData, opponentId, List.of(opponentLand));
        }
        putOntoBattlefield(gameData, playerId, ownLands);
        handCards.forEach(card -> gameData.addCardToHand(playerId, card));
        LibraryShuffleHelper.shuffleLibrary(gameData, playerId);
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId)
                + " puts the revealed lands onto the battlefield and into their hand and shuffles their library."));
        return Epilogue.FINISH;
    }

    private void putOntoBattlefield(GameData gameData, UUID controllerId, List<Card> cards) {
        if (cards.isEmpty()) {
            return;
        }

        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        List<Permanent> batch = new ArrayList<>();
        for (Card card : cards) {
            Permanent permanent = new Permanent(card, Zone.LIBRARY);
            permanent.tap();
            battlefieldEntryService.putPermanentOntoBattlefield(
                    gameData, controllerId, permanent, enterTappedTypes, batch);
            batch.add(permanent);
            gameLogService.append(gameData, GameLog.entersBattlefieldUnder(
                    card, gameData.playerIdToName.get(controllerId)));
            if (card.hasType(CardType.PLANESWALKER) && card.getLoyalty() != null) {
                permanent.setSummoningSick(false);
            }
        }
        for (Card card : cards) {
            battlefieldEntryService.processCreatureETBEffects(gameData, controllerId, card, null, false);
        }
    }
}
