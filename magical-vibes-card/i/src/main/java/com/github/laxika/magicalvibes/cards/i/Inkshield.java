package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "316")
@CardRegistration(set = "SLD", collectorNumber = "1694")
@CardRegistration(set = "C21", collectorNumber = "71")
@CardRegistration(set = "DSC", collectorNumber = "221")
public class Inkshield extends Card {

    public Inkshield() {
        addSpellEffect(PreventDamageEffect.toYou().combatOnly().andThen(
                CreateTokenEffect.creature("Inkling", 2, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.INKLING)
                        .withAmount(new EventValue()).withKeywords(Keyword.FLYING)));
    }
}
