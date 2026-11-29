package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallySetChosenCardCharacteristicsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PerpetuallySetChosenCardCharacteristicsEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallySetChosenCardCharacteristicsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PerpetuallySetChosenCardCharacteristicsEffect) effect;
        Card chosenCard = entry.getChosenObjectCard();
        // It is the card chosen from a hand; once it left that hand it is a new object (CR 400.7).
        if (chosenCard == null || gameData.playerHands.values().stream()
                .noneMatch(hand -> hand.stream().anyMatch(card -> card.getId().equals(chosenCard.getId())))) {
            return;
        }

        // The change is made to the card, not to its copiable values (CR 707.2): a copy of it copies its printed ones.
        gameData.setPerpetualColors(chosenCard.getId(), List.of(e.color()));
        gameData.setPerpetualManaCost(chosenCard, e.manaCost());
        gameLogService.append(gameData, GameLog.cardThen(chosenCard,
                " perpetually becomes " + e.color().name().toLowerCase()
                        + " and its mana cost perpetually becomes " + e.manaCost() + "."));
    }
}
