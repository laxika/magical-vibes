package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "4")
public class VrondissRageOfAncients extends Card {

    public VrondissRageOfAncients() {
        List<Ability> dragonSpiritTokenEffects =
                List.of(new TriggeredAbility(Triggers.dealsDamage(), new SacrificeSelfEffect()));
        CreateTokenEffect dragonSpiritToken =
                CreateTokenEffect.creature("Dragon Spirit", 5, 4, List.of(CardColor.RED, CardColor.GREEN),
                        CardSubtype.DRAGON, CardSubtype.SPIRIT)
                        .withAbilities(dragonSpiritTokenEffects);

        addTrigger(Triggers.dealtDamage(),
                new MayEffect(dragonSpiritToken, "Create a 5/4 Dragon Spirit creature token?"));
        addTrigger(Triggers.youRollOneOrMoreDice(),
                new MayEffect(DealDamageEffect.to(Subjects.source(), 1),
                        "Have Vrondiss deal 1 damage to itself?"));
    }
}
