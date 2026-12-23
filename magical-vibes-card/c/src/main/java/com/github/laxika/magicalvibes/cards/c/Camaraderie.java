package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "GRN", collectorNumber = "157")
@CardRegistration(set = "NCC", collectorNumber = "334")
@CardRegistration(set = "SCD", collectorNumber = "219")
public class Camaraderie extends Card {

    public Camaraderie() {
        DeterminedOnce creatures = new DeterminedOnce(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER));

        // You gain X life and draw X cards, where X is the number of creatures you control.
        addSpellEffect(new GainLifeEffect(creatures));
        addSpellEffect(new DrawCardEffect(creatures));

        // Creatures you control get +1/+1 until end of turn.
        addSpellEffect(BoostEffect.creaturesYouControl(1, 1));
    }
}
