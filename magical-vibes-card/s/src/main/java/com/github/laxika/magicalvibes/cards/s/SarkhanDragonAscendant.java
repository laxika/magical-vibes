package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.CanBeholdSubtype;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.BeholdEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TDM", collectorNumber = "118")
@CardRegistration(set = "FDC", collectorNumber = "172")
public class SarkhanDragonAscendant extends Card {

    public SarkhanDragonAscendant() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new ConditionalEffect(
                        new CanBeholdSubtype(CardSubtype.DRAGON),
                        new MayEffect(new BeholdEffect(CardSubtype.DRAGON), "Behold a Dragon?")),
                new ConditionalEffect(HappenedThisWay.beheld(), CreateTokenEffect.ofTreasureToken(1)));
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.DRAGON),
                        ObjectRelation.YOU_CONTROL),
                SequenceEffect.of(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.adds(CardSubtype.DRAGON),
                                Subjects.source()),
                        new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));
    }
}
