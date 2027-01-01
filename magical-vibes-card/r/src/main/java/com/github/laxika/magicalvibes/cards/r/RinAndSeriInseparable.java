package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1230")
@CardRegistration(set = "SLD", collectorNumber = "1508")
@CardRegistration(set = "SLD", collectorNumber = "1554")
@CardRegistration(set = "SLD", collectorNumber = "1910")
@CardRegistration(set = "MB2", collectorNumber = "362")
@CardRegistration(set = "M21", collectorNumber = "278")
public class RinAndSeriInseparable extends Card {

    public RinAndSeriInseparable() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardSubtypePredicate(CardSubtype.DOG)),
                CreateTokenEffect.creature("Cat", 1, 1, CardColor.GREEN, CardSubtype.CAT));
        addTrigger(Triggers.youCastSpell().withFilter(new CardSubtypePredicate(CardSubtype.CAT)),
                CreateTokenEffect.creature("Dog", 1, 1, CardColor.WHITE, CardSubtype.DOG));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{R}{G}{W}",
                List.of(
                        DealDamageEffect.toAnyTarget(new PermanentCount(
                                new PermanentHasSubtypePredicate(CardSubtype.DOG), CountScope.CONTROLLER)),
                        new GainLifeEffect(new PermanentCount(
                                new PermanentHasSubtypePredicate(CardSubtype.CAT), CountScope.CONTROLLER))
                ),
                "{R}{G}{W}, {T}: Rin and Seri deals damage to any target equal to the number of Dogs you control. "
                        + "You gain life equal to the number of Cats you control."
        ));
    }
}
