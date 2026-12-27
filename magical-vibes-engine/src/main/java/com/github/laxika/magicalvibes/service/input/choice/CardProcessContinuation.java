package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.WerewhatSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** The card chosen as a permanent's back face goes with it as it enters. */
@Component
@RequiredArgsConstructor
public class CardProcessContinuation implements CardChoiceContinuation<CardChoiceContext.ExileAsBackFace> {

    private final WerewhatSupport backFaceSupport;

    @Override
    public Set<Class<? extends CardChoiceContext.ExileAsBackFace>> contextTypes() {
        return Set.of(CardChoiceContext.ExileAsBackFace.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.ExileAsBackFace entering,
                          List<Card> cards) {
        return backFaceSupport.continueEntering(gameData, player, entering, cards);
    }
}
