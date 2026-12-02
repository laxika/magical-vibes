package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "DSC", collectorNumber = "24")
@CardRegistration(set = "DSC", collectorNumber = "53")
public class SadisticShellGame extends Card {

    public SadisticShellGame() {
        // Starting with the next opponent in turn order, each player chooses a creature you don't control. Destroy the
        // chosen creatures.
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()),
                        "a creature")
                .startingWith(ChoosePermanentsEffect.FirstChooser.NEXT_OPPONENT));
        addSpellEffect(new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
