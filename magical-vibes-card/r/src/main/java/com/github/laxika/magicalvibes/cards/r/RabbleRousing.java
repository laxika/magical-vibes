package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.HideawayEffect;
import com.github.laxika.magicalvibes.model.effect.PlayImprintedCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SNC", collectorNumber = "24")
public class RabbleRousing extends Card {

    public RabbleRousing() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new HideawayEffect(5));

        CreateTokenEffect citizen =
                CreateTokenEffect.creature("Citizen", 1, 1, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.CITIZEN)
                        .withAmount(new XValue());
        addTrigger(Triggers.youAttack(), SequenceEffect.of(
                citizen,
                new ConditionalEffect(Conditions.controlsAtLeast(10, new PermanentIsCreaturePredicate()),
                        new PlayImprintedCardWithoutPayingManaCostEffect())));
    }
}
