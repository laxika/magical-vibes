package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.Set;

@CardRegistration(set = "4ED", collectorNumber = "16")
@CardRegistration(set = "5ED", collectorNumber = "19")
@CardRegistration(set = "8ED", collectorNumber = "12")
@CardRegistration(set = "7ED", collectorNumber = "8")
@CardRegistration(set = "6ED", collectorNumber = "10")
@CardRegistration(set = "ICE", collectorNumber = "14")
@CardRegistration(set = "TMP", collectorNumber = "10")
@CardRegistration(set = "SUM", collectorNumber = "11")
@CardRegistration(set = "3ED", collectorNumber = "11")
@CardRegistration(set = "2ED", collectorNumber = "12")
@CardRegistration(set = "LEA", collectorNumber = "11")
@CardRegistration(set = "LEB", collectorNumber = "12")
public class CircleOfProtectionGreen extends Card {

    public CircleOfProtectionGreen() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                ChooseDamageSourceEffect.matching(new PermanentColorInPredicate(Set.of(CardColor.GREEN)), "green")
                        .andPrevent(PreventDamageEffect.toYou().onlyNextTime()),
                "The next time a green source of your choice would deal damage to you this turn, prevent that damage."
        ));
    }
}
