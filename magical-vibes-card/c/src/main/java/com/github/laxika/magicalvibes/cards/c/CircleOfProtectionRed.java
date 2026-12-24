package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.Set;

@CardRegistration(set = "4ED", collectorNumber = "17")
@CardRegistration(set = "2ED", collectorNumber = "13")
@CardRegistration(set = "3ED", collectorNumber = "12")
@CardRegistration(set = "9ED", collectorNumber = "11")
@CardRegistration(set = "6ED", collectorNumber = "11")
@CardRegistration(set = "8ED", collectorNumber = "13")
@CardRegistration(set = "7ED", collectorNumber = "9")
@CardRegistration(set = "5ED", collectorNumber = "20")
@CardRegistration(set = "ICE", collectorNumber = "15")
@CardRegistration(set = "TMP", collectorNumber = "11")
@CardRegistration(set = "ITP", collectorNumber = "3")
@CardRegistration(set = "RQS", collectorNumber = "3")
@CardRegistration(set = "SUM", collectorNumber = "12")
@CardRegistration(set = "LEA", collectorNumber = "12")
@CardRegistration(set = "LEB", collectorNumber = "13")
public class CircleOfProtectionRed extends Card {

    public CircleOfProtectionRed() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                ChooseDamageSourceEffect.matching(new PermanentColorInPredicate(Set.of(CardColor.RED)), "red")
                        .andPrevent(PreventDamageEffect.toYou().onlyNextTime()),
                "The next time a red source of your choice would deal damage to you this turn, prevent that damage."
        ));
    }
}
