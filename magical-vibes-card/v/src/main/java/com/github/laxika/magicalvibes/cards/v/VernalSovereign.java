package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ECC", collectorNumber = "135")
public class VernalSovereign extends Card {

    public VernalSovereign() {
        PermanentCount creaturesYouControl =
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER);
        CreateTokenEffect tokenEffect =
                CreateTokenEffect.creature("Elemental", 0, 0, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.ELEMENTAL)
                        .withAbilities(List.of(StaticAbility.of(new SetPowerToughnessToAmountEffect(creaturesYouControl, creaturesYouControl))));
        addTrigger(Triggers.enters(ObjectRelation.THIS), tokenEffect);
        addTrigger(Triggers.attacks(), tokenEffect);
    }
}
