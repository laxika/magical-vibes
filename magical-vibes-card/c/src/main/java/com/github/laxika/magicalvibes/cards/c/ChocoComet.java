package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "132")
public class ChocoComet extends Card {

    public ChocoComet() {
        List<Ability> birdTokenEffects = List.of(new TriggeredAbility(Triggers.enters(Triggers.LAND,
                ObjectRelation.YOU_CONTROL),
                BoostEffect.self(1, 0)));
        CreateTokenEffect birdToken = CreateTokenEffect.creature("Bird", 2, 2, CardColor.GREEN, CardSubtype.BIRD)
                .withAbilities(birdTokenEffects);

        addSpellEffect(DealDamageEffect.toAnyTarget(new XValue()));
        addSpellEffect(birdToken);
    }
}
