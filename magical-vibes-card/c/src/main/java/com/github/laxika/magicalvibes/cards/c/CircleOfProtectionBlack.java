package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.Set;

@CardRegistration(set = "3ED", collectorNumber = "9")
@CardRegistration(set = "2ED", collectorNumber = "10")
@CardRegistration(set = "4ED", collectorNumber = "14")
@CardRegistration(set = "5ED", collectorNumber = "17")
@CardRegistration(set = "6ED", collectorNumber = "8")
@CardRegistration(set = "7ED", collectorNumber = "6")
@CardRegistration(set = "8ED", collectorNumber = "10")
@CardRegistration(set = "9ED", collectorNumber = "10")
@CardRegistration(set = "ICE", collectorNumber = "12")
@CardRegistration(set = "TMP", collectorNumber = "8")
@CardRegistration(set = "ITP", collectorNumber = "2")
@CardRegistration(set = "RQS", collectorNumber = "2")
@CardRegistration(set = "SUM", collectorNumber = "9")
@CardRegistration(set = "LEB", collectorNumber = "10")
public class CircleOfProtectionBlack extends Card {

    public CircleOfProtectionBlack() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                ChooseDamageSourceEffect.matching(new PermanentColorInPredicate(Set.of(CardColor.BLACK)), "black")
                        .andPrevent(PreventDamageEffect.toYou().onlyNextTime()),
                "The next time a black source of your choice would deal damage to you this turn, prevent that damage."
        ));
    }
}
