package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "NEM", collectorNumber = "32")
public class Ensnare extends Card {

    public Ensnare() {
        addCastingOption(new AlternateHandCast(List.of(
                ReturnPermanentToHandCost.youControl(2, new PermanentHasSubtypePredicate(CardSubtype.ISLAND),
                        "Islands you control")
        )));
        addSpellEffect(new TapPermanentsEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentIsCreaturePredicate())));
    }
}
