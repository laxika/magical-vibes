package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "EOC", collectorNumber = "12")
@CardRegistration(set = "EOC", collectorNumber = "32")
public class PlanetaryAnnihilation extends Card {

    public PlanetaryAnnihilation() {
        addSpellEffect(ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 6, Subjects.allLands(), "six lands"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allLands(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
        addSpellEffect(DealDamageEffect.toEachCreature(6));
    }
}
