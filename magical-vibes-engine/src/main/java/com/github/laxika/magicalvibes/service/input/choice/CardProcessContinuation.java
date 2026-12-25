package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.PermanentAuctionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.BrilliantUltimatumSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachPlayerMayPutCardFromHandToBattlefieldSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.WerewhatSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Cards chosen in a process of several choices, which goes on with the next one: piles separated and then chosen from,
 * players each putting cards from their hands onto the battlefield, an auction, a permanent entering with the chosen
 * card as its back face.
 */
@Component
@RequiredArgsConstructor
public class CardProcessContinuation implements CardChoiceContinuation<CardChoiceContext> {

    private final BrilliantUltimatumSupport pileSupport;
    private final EachPlayerMayPutCardFromHandToBattlefieldSupport eachPlayerMayPutSupport;
    private final PermanentAuctionService permanentAuctionService;
    private final WerewhatSupport backFaceSupport;

    @Override
    public Set<Class<? extends CardChoiceContext>> contextTypes() {
        return Set.of(CardChoiceContext.SeparateIntoPiles.class, CardChoiceContext.EachPlayerMayPut.class,
                CardChoiceContext.AuctionPick.class, CardChoiceContext.ExileAsBackFace.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        return switch (context) {
            case CardChoiceContext.SeparateIntoPiles ignored -> {
                pileSupport.completePileSeparationStep1(gameData, cards.stream().map(Card::getId).toList());
                yield Epilogue.NEXT_PROMPT;
            }
            case CardChoiceContext.EachPlayerMayPut process ->
                    eachPlayerMayPutSupport.continueWith(gameData, player, process, cards);
            case CardChoiceContext.AuctionPick pick -> {
                permanentAuctionService.applyPick(gameData, pick, cards.getFirst());
                yield Epilogue.NONE;
            }
            case CardChoiceContext.ExileAsBackFace entering ->
                    backFaceSupport.continueEntering(gameData, player, entering, cards);
            default -> throw new IllegalStateException("Not a choice within a process: " + context);
        };
    }
}
