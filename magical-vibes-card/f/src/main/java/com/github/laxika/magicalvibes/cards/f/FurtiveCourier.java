package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MKM", collectorNumber = "59")
public class FurtiveCourier extends Card {

    public FurtiveCourier() {
        addStaticEffect(new ConditionalEffect(
                Conditions.sacrificedPermanentThisTurn(new CardTypePredicate(CardType.ARTIFACT)),
                new GrantEffectEffect(new CantBeBlockedEffect(), Subjects.source())));
        addTrigger(Triggers.attacks(), new DrawCardEffect(), new DiscardEffect(1, Subjects.you()));
    }
}
