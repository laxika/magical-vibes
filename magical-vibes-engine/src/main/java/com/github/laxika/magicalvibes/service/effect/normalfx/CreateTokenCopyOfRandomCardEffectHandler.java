package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfRandomCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CreateTokenCopyOfRandomCardEffectHandler implements NormalEffectHandlerBean {

    private final TokenCopySupport tokenCopySupport;
    private final CardCatalog cardCatalog;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopyOfRandomCardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var randomEffect = (CreateTokenCopyOfRandomCardEffect) effect;
        Card sourceCard = cardCatalog.createCard(gameData.random.pick(randomEffect.printings()));
        tokenCopySupport.createTokenCopies(
                gameData, entry, List.of(sourceCard),
                CreateTokenCopyOfTargetPermanentEffect.ofTarget());
    }
}
