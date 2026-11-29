package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReadAheadEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DMU", collectorNumber = "121")
@CardRegistration(set = "FDC", collectorNumber = "156")
public class TheElderDragonWar extends Card {

    public TheElderDragonWar() {
        addStaticEffect(new ReadAheadEffect(false));

        addSimultaneousTrigger(Triggers.chapter(1),
                DealDamageEffect.toEach(
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()),
                        2),
                DealDamageEffect.to(Subjects.eachOpponent(), 2));

        addTrigger(Triggers.chapter(2), SequenceEffect.of(
                new DiscardAnyNumberEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));

        addTrigger(Triggers.chapter(3), new CreateTokenEffect(
                "Dragon", 4, 4, CardColor.RED, List.of(CardSubtype.DRAGON),
                Set.of(Keyword.FLYING), Set.of()));
    }
}
