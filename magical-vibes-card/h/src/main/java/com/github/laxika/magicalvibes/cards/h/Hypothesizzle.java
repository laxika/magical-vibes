package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "GRN", collectorNumber = "178")
@CardRegistration(set = "MB1", collectorNumber = "178")
@CardRegistration(set = "OTP", collectorNumber = "48")
public class Hypothesizzle extends Card {

    public Hypothesizzle() {
        addSpellEffect(new DrawCardEffect(2));
        addSpellEffect(new MayEffect(
                SequenceEffect.of(
                        DiscardEffect.matching(1, Subjects.you(),
                                new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                        new ConditionalEffect(HappenedThisWay.discarded(),
                                new QueueReflexiveAbilityEffect(DealDamageEffect.toTargetCreature(4)))),
                "Discard a nonland card to deal 4 damage to target creature?"));
    }
}
