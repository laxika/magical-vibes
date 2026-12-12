package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtLeastPredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "22")
public class SurgicalPrecision extends Card {

    public SurgicalPrecision() {
        var creatureWithToughnessAtLeastFour = new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentToughnessAtLeastPredicate(4)
                )),
                "Target must be a creature with toughness 4 or greater.");

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy target creature with toughness 4 or greater. You gain 1 life",
                        List.of(new DestroyTargetPermanentEffect(), new GainLifeEffect(1)),
                        creatureWithToughnessAtLeastFour),
                new ChooseOneEffect.ChooseOneOption(
                        "You draw a card and gain 2 life",
                        List.of(new DrawCardEffect(1), new GainLifeEffect(2)))
        )));
    }
}
