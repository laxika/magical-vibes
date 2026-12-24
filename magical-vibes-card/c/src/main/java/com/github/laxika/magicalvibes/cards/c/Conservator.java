package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

@CardRegistration(set = "4ED", collectorNumber = "309")
@CardRegistration(set = "SUM", collectorNumber = "241")
@CardRegistration(set = "LEA", collectorNumber = "237")
@CardRegistration(set = "3ED", collectorNumber = "241")
@CardRegistration(set = "2ED", collectorNumber = "238")
@CardRegistration(set = "LEB", collectorNumber = "238")
public class Conservator extends Card {

    public Conservator() {
        addActivatedAbility(new ActivatedAbility(true, "{3}",
                List.of(PreventDamageEffect.toYou().preventingNext(2)),
                "{3}, {T}: Prevent the next 2 damage that would be dealt to you this turn."));
    }
}
