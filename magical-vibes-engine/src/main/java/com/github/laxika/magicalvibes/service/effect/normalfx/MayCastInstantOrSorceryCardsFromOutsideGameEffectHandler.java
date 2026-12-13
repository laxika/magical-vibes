package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastCardFromOutsideGameWithNormalCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastInstantOrSorceryCardsFromOutsideGameEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Queues exclusive normal-cost cast offers for instant and sorcery sideboard cards, a modal double-faced card whose
 * back face is one included (CR 712.8c).
 */
@Component
public class MayCastInstantOrSorceryCardsFromOutsideGameEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastInstantOrSorceryCardsFromOutsideGameEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> cards = com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, controllerId).stream()
                .filter(OutsideGameNormalCostCastSupport::isInstantOrSorceryCard)
                .toList();
        UUID offerGroupId = UUID.randomUUID();
        for (int i = cards.size() - 1; i >= 0; i--) {
            Card card = cards.get(i);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    card,
                    controllerId,
                    List.of(new MayCastCardFromOutsideGameWithNormalCostEffect(offerGroupId)),
                    GameText.builder()
                            .text("Cast ")
                            .ref(FaceDownVisibility.ref(gameData, card))
                            .text(" from outside the game?")
                            .build(),
                    card.getId()));
        }
    }
}
