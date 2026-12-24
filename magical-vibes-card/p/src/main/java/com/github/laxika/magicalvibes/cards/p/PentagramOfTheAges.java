package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;


@CardRegistration(set = "ICE", collectorNumber = "332")
@CardRegistration(set = "6ED", collectorNumber = "306")
@CardRegistration(set = "5ED", collectorNumber = "394")
@CardRegistration(set = "ME4", collectorNumber = "220")
public class PentagramOfTheAges extends Card {

    public PentagramOfTheAges() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYou().onlyNextTime()),
                "The next time a source of your choice would deal damage to you this turn, prevent that damage."
        ));
    }
}
