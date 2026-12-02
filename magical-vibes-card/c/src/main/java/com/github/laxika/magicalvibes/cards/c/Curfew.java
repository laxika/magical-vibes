package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "USG", collectorNumber = "68")
@CardRegistration(set = "BRB", collectorNumber = "17")
public class Curfew extends Card {

    public Curfew() {
        // Each player returns a creature they control to its owner's hand.
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()), "a creature"));
        addSpellEffect(new ReturnToHandEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
