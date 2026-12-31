package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentFromTargetPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEquippedPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "220")
@CardRegistration(set = "CMM", collectorNumber = "335")
public class AkiriFearlessVoyager extends Card {

    public AkiriFearlessVoyager() {
        addTrigger(Triggers.youAttackPlayer(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackedWith(new PermanentIsEquippedPredicate())),
                new DrawCardEffect());

        addActivatedAbility(new ActivatedAbility(
                false,
                "{W}",
                List.of(
                        ChoosePermanentsEffect.upTo(1, Subjects.attachmentsOf(Subjects.creaturesYouControl(),
                                        new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)),
                                "an Equipment attached to a creature you control"),
                        new UnattachEquipmentFromTargetPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)),
                        new TapPermanentsEffect(Subjects.thisWay(StepKind.UNATTACH)),
                        new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.thisWay(StepKind.UNATTACH))),
                "{W}: You may unattach an Equipment from a creature you control. "
                        + "If you do, tap that creature and it gains indestructible until end of turn."));
    }
}
