package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.Set;

@CardRegistration(set = "5ED", collectorNumber = "31")
@CardRegistration(set = "LEG", collectorNumber = "18")
@CardRegistration(set = "ME1", collectorNumber = "13")
public class GreaterRealmOfPreservation extends Card {

    public GreaterRealmOfPreservation() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{W}",
                ChooseDamageSourceEffect.matching(new PermanentColorInPredicate(Set.of(CardColor.BLACK, CardColor.RED)), "black or red")
                        .andPrevent(PreventDamageEffect.toYou().onlyNextTime()),
                "The next time a black or red source of your choice would deal damage to you this turn, prevent that damage."
        ));
    }
}
