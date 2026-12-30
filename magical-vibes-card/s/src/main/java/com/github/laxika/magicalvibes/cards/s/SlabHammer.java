package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BFZ", collectorNumber = "227")
public class SlabHammer extends Card {

    public SlabHammer() {
        addTrigger(Triggers.attacks(), new MayEffect(
                SequenceEffect.of(
                        ReturnToHandEffect.oneChosenBy(Subjects.you(),
                                new PermanentIsLandPredicate(), "a land you control"),
                        new ConditionalEffect(HappenedThisWay.returned(),
                                BoostEffect.of(Subjects.triggering(), new Fixed(2), new Fixed(2)))),
                "Return a land you control to its owner's hand?"));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
