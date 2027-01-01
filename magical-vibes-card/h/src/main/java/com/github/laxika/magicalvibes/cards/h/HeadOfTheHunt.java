package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;


@CardRegistration(set = "HOB", collectorNumber = "75")
public class HeadOfTheHunt extends Card {

    public HeadOfTheHunt() {
        addStaticEffect(new ExileOpponentCreaturesInsteadOfDyingEffect(
                false,
                new QueueReflexiveAbilityEffect(
                        CreateTokenEffect.creature("Wolf", 2, 2, CardColor.GREEN, CardSubtype.WOLF))));
    }
}
