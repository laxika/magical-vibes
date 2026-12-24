package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import java.util.Set;

@CardRegistration(set = "INV", collectorNumber = "36")
public class SamiteMinistration extends Card {

    public SamiteMinistration() {
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYou()
                .andThen(PreventionRider.of(new QueueReflexiveAbilityEffect(new GainLifeEffect(new EventValue())))
                        .ifFrom(new PermanentColorInPredicate(Set.of(CardColor.BLACK, CardColor.RED)))))
                .forEach(this::addSpellEffect);
    }
}
