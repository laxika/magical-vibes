package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;


@CardRegistration(set = "5ED", collectorNumber = "16")
@CardRegistration(set = "4ED", collectorNumber = "13")
@CardRegistration(set = "5DN", collectorNumber = "8")
@CardRegistration(set = "ATQ", collectorNumber = "4")
public class CircleOfProtectionArtifacts extends Card {

    public CircleOfProtectionArtifacts() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                ChooseDamageSourceEffect.matching(new PermanentIsArtifactPredicate(), "artifact")
                        .andPrevent(PreventDamageEffect.toYou().onlyNextTime()),
                "The next time an artifact source of your choice would deal damage to you this turn, prevent that damage."
        ));
    }
}
