package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import java.util.Set;

@CardRegistration(set = "MIR", collectorNumber = "38")
public class Shadowbane extends Card {

    public Shadowbane() {
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYouAnd(Subjects.creaturesYouControl()).onlyNextTime()
                .andThen(PreventionRider.of(new GainLifeEffect(new EventValue())).ifFrom(new PermanentColorInPredicate(Set.of(CardColor.BLACK)))))
                .forEach(this::addSpellEffect);
    }
}
