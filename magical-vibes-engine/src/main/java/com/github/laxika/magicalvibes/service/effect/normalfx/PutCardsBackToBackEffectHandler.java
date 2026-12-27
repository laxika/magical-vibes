package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsBackToBackEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Resolves {@link PutCardsBackToBackEffect}. */
@Component
@RequiredArgsConstructor
public class PutCardsBackToBackEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCardsBackToBackEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PutCardsBackToBackEffect e = (PutCardsBackToBackEffect) effect;
        Card front = only(gameData, entry, e, e.front());
        Card back = only(gameData, entry, e, e.back());
        if (front == null) {
            return;
        }
        UUID controllerId = entry.getControllerId();
        gameData.playerDecks.get(controllerId).removeIf(card -> card == front || card == back);
        gameData.addCardToHand(controllerId, back == null ? front : combined(front, back));
    }

    private Card only(GameData gameData, StackEntry entry, PutCardsBackToBackEffect e, CardSubject subject) {
        return subjectResolutionService.locatedCards(gameData, entry, e, subject).stream()
                .map(SubjectResolutionService.LocatedCard::card).findFirst().orElse(null);
    }

    private static Card combined(Card front, Card back) {
        Card combined = front.createRuntimeCopy();
        Card backFace = back.createRuntimeCopy();
        backFace.setBackFaceCard(null);
        backFace.setModalDoubleFaced(false);
        combined.setBackFaceCard(backFace);
        combined.setModalDoubleFaced(true);
        return combined;
    }
}
