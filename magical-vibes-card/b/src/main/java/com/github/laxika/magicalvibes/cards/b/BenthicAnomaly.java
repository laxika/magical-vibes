package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M3C", collectorNumber = "46")
public class BenthicAnomaly extends Card {

    public BenthicAnomaly() {
        addTrigger(Triggers.youCastThisSpell(),
                ChoosePermanentsEffect.oneForEach(Subjects.eachOpponent(), Subjects.allCreatures(),
                        "a creature that opponent controls").keptApart(),
                ChoosePermanentsEffect.exactly(1, Subjects.thisWay(StepKind.CHOOSE_APART),
                        "one of those creatures to copy"),
                CreateTokenCopyOfTargetPermanentEffect.of(Subjects.thisWay(StepKind.CHOOSE))
                        .except(CopyExceptions.NONE
                                .alsoWithBasePowerToughness(AmountThisWay.chosenPermanentsPower(StepKind.CHOOSE_APART),
                                        AmountThisWay.chosenPermanentsToughness(StepKind.CHOOSE_APART))
                                .alsoACreatureOfTypes(CardSubtype.ELDRAZI)
                                .alsoColorless()));
    }
}
