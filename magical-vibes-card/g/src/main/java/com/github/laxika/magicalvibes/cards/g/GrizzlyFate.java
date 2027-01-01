package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "JUD", collectorNumber = "119")
@CardRegistration(set = "VMA", collectorNumber = "215")
public class GrizzlyFate extends Card {

    public GrizzlyFate() {
        CreateTokenEffect twoBears = CreateTokenEffect.creature("Bear", 2, 2, CardColor.GREEN, CardSubtype.BEAR)
                .withAmount(2);
        CreateTokenEffect fourBears = CreateTokenEffect.creature("Bear", 2, 2, CardColor.GREEN, CardSubtype.BEAR)
                .withAmount(4);
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.cardsInGraveyardAtLeast(7), twoBears, fourBears));
        addCastingOption(new FlashbackCast("{5}{G}{G}"));
    }
}
