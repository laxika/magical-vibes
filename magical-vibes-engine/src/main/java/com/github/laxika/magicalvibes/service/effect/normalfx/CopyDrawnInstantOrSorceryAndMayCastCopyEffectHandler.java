package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyDrawnInstantOrSorceryAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Creates and parks the copy revealed by God-Eternal Kefnet. */
@Component
@RequiredArgsConstructor
public class CopyDrawnInstantOrSorceryAndMayCastCopyEffectHandler implements NormalEffectHandlerBean {

    private final CopySupport copySupport;
    private final ExileService exileService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyDrawnInstantOrSorceryAndMayCastCopyEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CopyDrawnInstantOrSorceryAndMayCastCopyEffect copyEffect =
                (CopyDrawnInstantOrSorceryAndMayCastCopyEffect) effect;
        // "Copy that card": the card revealed as it was drawn, as the ability triggered (its last-known information if
        // it left the hand meanwhile).
        Card drawnCard = entry.triggeringSpellOrCard();
        if (drawnCard == null || !drawnCard.hasType(CardType.INSTANT) && !drawnCard.hasType(CardType.SORCERY)) {
            return;
        }
        Card copy = copySupport.createCopyCard(drawnCard);
        copy.addStaticEffect(new ReduceOwnCastCostEffect(new Fixed(2)));

        exileService.exileCard(gameData, entry.getControllerId(), copy);
        // "The copy is created in and cast from your hand" (ruling, CR 707.12).
        gameData.castCopyCreationZones.put(copy.getId(), Zone.HAND);
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                copy,
                entry.getControllerId(),
                List.of(copyEffect),
                GameText.builder()
                        .text("Cast the copy of ")
                        .ref(FaceDownVisibility.ref(gameData, copy))
                        .text(" paying its mana cost reduced by {2}?")
                        .build(),
                copy.getId()
        ));
    }
}
