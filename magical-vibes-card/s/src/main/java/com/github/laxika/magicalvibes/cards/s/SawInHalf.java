package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SLD", collectorNumber = "1755")
@CardRegistration(set = "MAR", collectorNumber = "21")
@CardRegistration(set = "OMB", collectorNumber = "21")
@CardRegistration(set = "BLC", collectorNumber = "113")
public class SawInHalf extends Card {

    public SawInHalf() {
        target(TargetFilters.creature())
                .addSpellEffect(DestroyTargetPermanentEffect.eachTarget());
        // "If that creature dies this way, its controller creates two tokens that are copies of that creature, except
        // their power is half that creature's power and their toughness is half that creature's toughness. Round up
        // each time": its power and toughness as it last existed on the battlefield (ruling).
        addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.of(Subjects.departedThisWay(StepKind.DESTROY))
                .withAmount(new Scaled(AmountThisWay.died(StepKind.DESTROY), 2)).except(CopyExceptions.NONE
                .alsoWithBasePowerToughness(new HalvedRoundedUp(new AmountThisWay(StepKind.DESTROY, AmountThisWay.Stat.POWER)
                                .keepingNegative()), new HalvedRoundedUp(new AmountThisWay(StepKind.DESTROY, AmountThisWay.Stat.TOUGHNESS)
                                .keepingNegative())))
                .forController(Subjects.playersThisWay(StepKind.DESTROY)));
    }
}
