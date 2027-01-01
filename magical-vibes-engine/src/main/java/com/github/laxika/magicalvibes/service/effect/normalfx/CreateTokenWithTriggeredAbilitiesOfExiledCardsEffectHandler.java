package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenWithTriggeredAbilitiesOfExiledCardsEffect;
import java.util.ArrayList;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CreateTokenWithTriggeredAbilitiesOfExiledCardsEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenWithTriggeredAbilitiesOfExiledCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateTokenEffect token = ((CreateTokenWithTriggeredAbilitiesOfExiledCardsEffect) effect).token();
        List<Ability> abilities = new ArrayList<>(token.profile().abilities());
        if (entry.getSourcePermanentId() != null) {
            for (Card card : gameData.getCardsExiledWith(entry.getSourcePermanentId(), entry.getCard())) {
                abilities.addAll(card.getTriggeredAbilities());
            }
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), List.of(token.withAbilities(abilities)), false);
    }
}
