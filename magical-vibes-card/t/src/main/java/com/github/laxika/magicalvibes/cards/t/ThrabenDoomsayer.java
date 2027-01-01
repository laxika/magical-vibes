package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "DKA", collectorNumber = "25")
@CardRegistration(set = "C20", collectorNumber = "104")
public class ThrabenDoomsayer extends Card {

    public ThrabenDoomsayer() {
        // {T}: Create a 1/1 white Human creature token.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN)),
                "{T}: Create a 1/1 white Human creature token."));

        // Fateful hour — As long as you have 5 or less life, other creatures you control get +2/+2.
        addStaticEffect(new ConditionalEffect(Conditions.lifeAtMost(5), new StaticBoostEffect(2, 2, Subjects.otherCreaturesYouControl())));
    }
}
