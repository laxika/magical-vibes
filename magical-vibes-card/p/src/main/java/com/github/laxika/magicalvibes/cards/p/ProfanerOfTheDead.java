package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentToughness;
import com.github.laxika.magicalvibes.model.effect.ExploitEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DTK", collectorNumber = "70")
public class ProfanerOfTheDead extends Card {

    public ProfanerOfTheDead() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new MayEffect(new ExploitEffect(), "Sacrifice a creature?"));
        // Return to their owners' hands all creatures your opponents control with toughness less than the exploited
        // creature's toughness (as it last existed on the battlefield).
        addTrigger(Triggers.exploits(), new ReturnToHandEffect(Subjects.controlledBy(Subjects.eachOpponent(),
                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                        PermanentStatAmountPredicate.lessThan(PermanentStatAmountPredicate.Stat.TOUGHNESS,
                                new SacrificedPermanentToughness()))))));
    }
}
