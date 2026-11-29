package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.p.PhoenixWardenOfFire;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "229")
@CardRegistration(set = "FIN", collectorNumber = "397")
@CardRegistration(set = "FIN", collectorNumber = "494")
@CardRegistration(set = "FIN", collectorNumber = "542")
public class JoshuaPhoenixsDominant extends Card {

    public JoshuaPhoenixsDominant() {
        setBackFaceCard(new PhoenixWardenOfFire());

        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(DiscardAnyNumberEffect.upTo(2), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}{R}{W}",
                List.of(new ExileSelfAndReturnTransformedEffect()),
                "{3}{R}{W}, {T}: Exile Joshua, then return it to the battlefield transformed under its owner's control. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    @Override
    public String getBackFaceClassName() {
        return "PhoenixWardenOfFire";
    }
}
