package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

/**
 * With two players, "choose left or right" changes nothing and "the next player in that direction" is the other
 * player, so each player chooses a creature they don't control, starting with you (required-by-multiplayer.md
 * entry 16 has the direction).
 */
@CardRegistration(set = "C13", collectorNumber = "52")
public class OrderOfSuccession extends Card {

    public OrderOfSuccession() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneTheyDontControl(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()),
                        "a creature controlled by the next player")
                .startingWith(ChoosePermanentsEffect.FirstChooser.YOU));
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.thisWay(StepKind.CHOOSE), Duration.PERMANENT)
                .gainedBy(Subjects.itsChooser()));
    }
}
