package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateRandomCardCopyAndMayCastEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastCopyWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Resolves a fixed random-card copy effect and offers the copy for free casting. */
@Component
@RequiredArgsConstructor
public class CreateRandomCardCopyAndMayCastEffectHandler implements NormalEffectHandlerBean {

    private final CopySupport copySupport;
    private final GameLogService gameLogService;
    private final CardCatalog cardCatalog;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateRandomCardCopyAndMayCastEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateRandomCardCopyAndMayCastEffect randomEffect =
                (CreateRandomCardCopyAndMayCastEffect) effect;
        Card selectedCard = cardCatalog.createCard(randomEffect.printings()
                .get(ThreadLocalRandom.current().nextInt(randomEffect.printings().size())));
        // The copy is not put into exile here: it is exiled only once its controller accepts the free cast
        // (MayCastCopyWithoutPayingHandler), so a declined copy never appears in any zone.
        Card copy = copySupport.createCopyCard(selectedCard);
        gameLogService.append(gameData, GameLog.cardTextCard(
                entry.getCard(), " creates a copy of ", copy, "."));
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                copy,
                entry.getControllerId(),
                List.of(new MayCastCopyWithoutPayingManaCostEffect()),
                GameText.builder()
                        .text("Cast the copy of ")
                        .ref(FaceDownVisibility.ref(gameData, copy))
                        .text(" without paying its mana cost?")
                        .build(),
                copy.getId()));
    }
}
