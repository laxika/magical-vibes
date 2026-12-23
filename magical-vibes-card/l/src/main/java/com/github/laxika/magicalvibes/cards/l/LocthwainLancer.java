package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOC", collectorNumber = "27")
@CardRegistration(set = "MOC", collectorNumber = "114")
public class LocthwainLancer extends Card {

    public LocthwainLancer() {
        SequenceEffect deathEffect = SequenceEffect.of(
                new LoseLifeEffect(1, Subjects.eachOpponent()),
                new DrawCardEffect(1));

        addTrigger(Triggers.dies(
                        new PermanentAllOfPredicate(List.of(Triggers.NONTOKEN, new PermanentHasSubtypePredicate(CardSubtype.KNIGHT))),
                        ObjectRelation.YOU_CONTROL),
                deathEffect);
    }
}
