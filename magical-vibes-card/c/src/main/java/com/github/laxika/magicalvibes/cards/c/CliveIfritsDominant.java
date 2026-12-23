package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.i.IfritWardenOfInferno;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.ColorManaSymbolsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "133")
@CardRegistration(set = "FIN", collectorNumber = "318")
@CardRegistration(set = "FIN", collectorNumber = "385")
@CardRegistration(set = "FIN", collectorNumber = "458")
@CardRegistration(set = "FIN", collectorNumber = "530")
public class CliveIfritsDominant extends Card {

    public CliveIfritsDominant() {
        setBackFaceCard(new IfritWardenOfInferno());

        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                SequenceEffect.oneAction(new DiscardHandEffect(), new DrawCardEffect(
                        new ColorManaSymbolsAmongControlledPermanents(ManaColor.RED))),
                "Discard your hand and draw cards equal to your devotion to red?"));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}{R}{R}",
                List.of(new ExileSelfAndReturnTransformedEffect()),
                "{4}{R}{R}, {T}: Exile Clive, then return it to the battlefield transformed under its owner's control. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    @Override
    public String getBackFaceClassName() {
        return "IfritWardenOfInferno";
    }
}
