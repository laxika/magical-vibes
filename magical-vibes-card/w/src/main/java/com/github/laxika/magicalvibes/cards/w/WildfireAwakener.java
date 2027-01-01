package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOC", collectorNumber = "44")
@CardRegistration(set = "MOC", collectorNumber = "131")
public class WildfireAwakener extends Card {

    public WildfireAwakener() {
        List<Ability> elementalTokenEffects = List.of(
                new TriggeredAbility(Triggers.becomesTapped(),
                        DealDamageEffect.to(Subjects.targetPlayer(), 1)));

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Elemental", 1, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                        .withAmount(new XValue()).withAbilities(elementalTokenEffects));
    }
}
