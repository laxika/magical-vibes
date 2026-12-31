package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ECL", collectorNumber = "195")
@CardRegistration(set = "ECL", collectorNumber = "329")
public class SpryAndMighty extends Card {

    public SpryAndMighty() {
        DynamicAmount difference = new DeterminedOnce(AmountThisWay.chosenPermanentsPower(StepKind.CHOOSE).difference());

        addSpellEffect(ChoosePermanentsEffect.exactly(2, Subjects.creaturesYouControl(), "two creatures you control"));
        // With fewer than two creatures there is no difference between them, and nothing happens.
        addSpellEffect(new ConditionalEffect(
                HappenedThisWay.atLeast(StepKind.CHOOSE, 2),
                SequenceEffect.of(
                        new DrawCardEffect(difference),
                        BoostEffect.each(Subjects.thisWay(StepKind.CHOOSE), difference, difference),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.thisWay(StepKind.CHOOSE),
                                Duration.UNTIL_END_OF_TURN))));
    }
}
