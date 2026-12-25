package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** An opponent chose which of a searcher's revealed cards go to that player's hand; the others are shuffled back. */
@Component
@RequiredArgsConstructor
public class HandRestIntoLibraryContinuation implements CardChoiceContinuation<CardChoiceContext.HandRestIntoLibrary> {

    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends CardChoiceContext.HandRestIntoLibrary>> contextTypes() {
        return Set.of(CardChoiceContext.HandRestIntoLibrary.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.HandRestIntoLibrary context,
                          List<Card> cards) {
        UUID ownerId = context.ownerId();
        cards.forEach(card -> gameData.addCardToHand(ownerId, card));
        context.cards().stream().filter(card -> !cards.contains(card))
                .forEach(gameData.playerDecks.get(ownerId)::add);
        LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(ownerId) + " puts " + cards.size()
                + " revealed cards into their hand and shuffles the rest into their library."));
        return Epilogue.FINISH;
    }
}
