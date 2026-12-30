package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DST", collectorNumber = "146")
@CardRegistration(set = "V10", collectorNumber = "13")
@CardRegistration(set = "MPS", collectorNumber = "49")
@CardRegistration(set = "A25", collectorNumber = "233")
@CardRegistration(set = "2XM", collectorNumber = "292")
@CardRegistration(set = "BRR", collectorNumber = "57")
@CardRegistration(set = "ARC", collectorNumber = "118")
public class SunderingTitan extends Card {

    public SunderingTitan() {
        CardEffect choice = ChoosePermanentsEffect.oneOfEach(
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsLandPredicate()),
                "a land of each basic land type", ChoosePermanentsEffect.Each.ofSubtypes(CardSubtype.basicLandTypes()));
        CardEffect destruction = new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE));
        addTrigger(Triggers.enters(ObjectRelation.THIS), choice, destruction);
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), choice, destruction);
    }
}
