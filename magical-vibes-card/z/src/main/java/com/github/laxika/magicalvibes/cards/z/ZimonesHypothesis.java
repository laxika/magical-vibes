package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseManaValueParityAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "206")
@CardRegistration(set = "DSC", collectorNumber = "15")
@CardRegistration(set = "DSC", collectorNumber = "46")
public class ZimonesHypothesis extends Card {

    public ZimonesHypothesis() {
        addSpellEffect(new MayEffect(
                SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentIsCreaturePredicate()), "a creature"),
                        new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE)),
                "Put a +1/+1 counter on a creature?"));
        addSpellEffect(new ChooseManaValueParityAtResolutionEffect());
        addSpellEffect(ReturnToHandEffect.allPermanentsMatching(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentHasChosenParityPredicate(PermanentHasChosenParityPredicate.Quality.POWER)))));
    }
}
