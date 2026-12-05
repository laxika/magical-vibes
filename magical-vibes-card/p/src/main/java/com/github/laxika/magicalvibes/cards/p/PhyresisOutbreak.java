package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.PoisonCounters;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GivePoisonCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ONC", collectorNumber = "12")
@CardRegistration(set = "ONC", collectorNumber = "50")
public class PhyresisOutbreak extends Card {

    public PhyresisOutbreak() {
        // Each opponent gets a poison counter. Then each creature your opponents control gets -1/-1 until end of turn
        // for each poison counter its controller has.
        DynamicAmount itsControllersPoison = new Scaled(new PoisonCounters(CountScope.SOURCE_CONTROLLER), -1);
        addSpellEffect(new GivePoisonCountersEffect(1, Subjects.eachOpponent()));
        addSpellEffect(BoostEffect.perBoosted(Subjects.creaturesYourOpponentsControl(), itsControllersPoison,
                itsControllersPoison));
    }
}
