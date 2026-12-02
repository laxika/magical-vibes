package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "877")
@CardRegistration(set = "AFC", collectorNumber = "39")
@CardRegistration(set = "DRC", collectorNumber = "49")
public class DruidOfPurification extends Card {

    public DruidOfPurification() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                                Subjects.controlledBy(Subjects.eachOpponent(), new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsArtifactPredicate(),
                                        new PermanentIsEnchantmentPredicate()))),
                                "an artifact or enchantment")
                        .startingWith(ChoosePermanentsEffect.FirstChooser.YOU)
                        .eachMayChooseNone(),
                new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
