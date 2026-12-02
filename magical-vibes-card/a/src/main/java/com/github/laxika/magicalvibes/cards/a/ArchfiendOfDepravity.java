package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRF", collectorNumber = "62")
@CardRegistration(set = "FIC", collectorNumber = "273")
@CardRegistration(set = "SCD", collectorNumber = "67")
@CardRegistration(set = "E01", collectorNumber = "31")
public class ArchfiendOfDepravity extends Card {

    public ArchfiendOfDepravity() {
        PermanentSubject theirCreatures = Subjects.controlledBy(Subjects.triggeringPlayer(),
                new PermanentIsCreaturePredicate());
        addTrigger(Triggers.endStep(ActivePlayer.OPPONENT),
                ChoosePermanentsEffect.upTo(2, theirCreatures, "up to two creatures you control")
                        .chosenBy(Subjects.triggeringPlayer()),
                new SacrificeSelfEffect(Subjects.except(theirCreatures, Subjects.thisWay(StepKind.CHOOSE)),
                        Subjects.triggeringPlayer()));
    }
}
