package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanBecomeTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOM", collectorNumber = "180")
@CardRegistration(set = "DDU", collectorNumber = "57")
@CardRegistration(set = "SLD", collectorNumber = "2097")
@CardRegistration(set = "2XM", collectorNumber = "276")
@CardRegistration(set = "C13", collectorNumber = "247")
@CardRegistration(set = "C14", collectorNumber = "254")
@CardRegistration(set = "MOC", collectorNumber = "366")
@CardRegistration(set = "C21", collectorNumber = "253")
@CardRegistration(set = "TDC", collectorNumber = "322")
@CardRegistration(set = "M3C", collectorNumber = "301")
@CardRegistration(set = "BRC", collectorNumber = "151")
@CardRegistration(set = "ONC", collectorNumber = "138")
@CardRegistration(set = "C18", collectorNumber = "212")
@CardRegistration(set = "C16", collectorNumber = "263")
@CardRegistration(set = "FDC", collectorNumber = "273")
@CardRegistration(set = "CM2", collectorNumber = "202")
public class MyrBattlesphere extends Card {

    public MyrBattlesphere() {
        // When this creature enters, create four 1/1 colorless Myr artifact creature tokens.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Myr", 1, 1, CardSubtype.MYR).withAmount(4)
                        .withTypes(CardType.ARTIFACT));

        // Whenever this creature attacks, you may tap X untapped Myr you control.
        // If you do, this creature gets +X/+0 until end of turn and deals X damage
        // to the player or planeswalker it's attacking. X is the number chosen.
        AmountThisWay x = new AmountThisWay(StepKind.CHOOSE);
        addTrigger(Triggers.attacks(), SequenceEffect.of(
                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.you(),
                                new PermanentAllOfPredicate(List.of(new PermanentHasSubtypePredicate(CardSubtype.MYR),
                                        new PermanentCanBecomeTappedPredicate()))),
                        "any number of untapped Myr you control to tap"),
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)),
                BoostEffect.self(x, new Fixed(0)),
                DealDamageEffect.toPlayerOrPlaneswalkerAttackedBy(Subjects.source(), x)));
    }
}
