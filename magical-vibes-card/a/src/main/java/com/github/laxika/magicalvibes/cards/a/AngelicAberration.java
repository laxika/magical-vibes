package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M3C", collectorNumber = "39")
public class AngelicAberration extends Card {

    private static final PermanentAllOfPredicate SMALL_CREATURE = new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentAnyOfPredicate(List.of(
                    new PermanentBasePowerAtMostPredicate(1),
                    new PermanentBaseToughnessAtMostPredicate(1)
            ))
    ));

    public AngelicAberration() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                SacrificePermanentsEffect.anyNumber(SMALL_CREATURE, Subjects.you()),
                CreateTokenEffect.colorlessCreature("Eldrazi Angel", 4, 4, CardSubtype.ELDRAZI, CardSubtype.ANGEL)
                        .withAmount(new AmountThisWay(StepKind.SACRIFICE))
                        .withKeywords(Keyword.FLYING, Keyword.VIGILANCE));
    }
}
