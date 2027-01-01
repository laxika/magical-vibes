package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ISD", collectorNumber = "213")
@CardRegistration(set = "DDQ", collectorNumber = "1")
@CardRegistration(set = "SIS", collectorNumber = "62")
@CardRegistration(set = "2XM", collectorNumber = "197")
@CardRegistration(set = "VOC", collectorNumber = "155")
public class GeistOfSaintTraft extends Card {

    public GeistOfSaintTraft() {
        addTrigger(Triggers.attacks(), CreateTokenEffect.creature("Angel", 4, 4, CardColor.WHITE, CardSubtype.ANGEL)
                .withKeywords(Keyword.FLYING).tappedAndAttacking().exiledAtEndOfCombat());
    }
}
