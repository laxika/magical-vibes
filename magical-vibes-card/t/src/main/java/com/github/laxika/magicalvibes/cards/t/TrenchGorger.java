package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CMD", collectorNumber = "65")
public class TrenchGorger extends Card {

    public TrenchGorger() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new MayEffect(
                        SequenceEffect.of(
                                SearchLibraryEffect.anyNumberExiledWithSource(
                                        new CardTypePredicate(CardType.LAND)),
                                new SetBasePowerToughnessToAmountEffect(
                                        new AmountThisWay(StepKind.EXILE),
                                        new AmountThisWay(StepKind.EXILE),
                                        Subjects.source())),
                        "Search your library for any number of land cards?"));
    }
}
