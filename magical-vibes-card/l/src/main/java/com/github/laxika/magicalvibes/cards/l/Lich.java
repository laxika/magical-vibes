package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CantLoseGameFromLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEqualToLifeTotalAsEntersEffect;
import com.github.laxika.magicalvibes.model.effect.NefariousLichLifeGainReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "2ED", collectorNumber = "114")
@CardRegistration(set = "ME4", collectorNumber = "89")
@CardRegistration(set = "LEA", collectorNumber = "113")
@CardRegistration(set = "LEB", collectorNumber = "114")
public class Lich extends Card {

    public Lich() {
        addStaticEffect(new LoseLifeEqualToLifeTotalAsEntersEffect());
        addStaticEffect(new CantLoseGameFromLifeEffect());
        addStaticEffect(new NefariousLichLifeGainReplacementEffect());
        // "Sacrifice that many nontoken permanents. If you can't, you lose the game."
        addTrigger(Triggers.youAreDealtDamage(),
                new SacrificePermanentsEffect(new EventValue(), new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                        Subjects.you()).withSimultaneousChoices(),
                new ConditionalEffect(new NotCondition(HappenedThisWay.atLeast(StepKind.SACRIFICE, new EventValue())),
                        new ControllerLosesGameEffect()));
        addTrigger(Triggers.putIntoGraveyardFrom(Zone.BATTLEFIELD, ObjectRelation.THIS), new ControllerLosesGameEffect());
    }
}
