package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "GN3", collectorNumber = "23")
@CardRegistration(set = "SCD", collectorNumber = "43")
public class AnglerTurtle extends Card {

    public AnglerTurtle() {
        // Creatures your opponents control attack each combat if able.
        addStaticEffect(new MustAttackEffect(Subjects.creaturesYourOpponentsControl()));
    }
}
