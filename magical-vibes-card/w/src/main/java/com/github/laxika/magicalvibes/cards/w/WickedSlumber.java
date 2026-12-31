package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "MOM", collectorNumber = "84")
public class WickedSlumber extends Card {

    public WickedSlumber() {
        target(TargetFilters.creature(), 0, 2)
                .addSpellEffect(new TapPermanentsEffect(Subjects.target()))
                .addSpellEffect(putAStunCounterOnEitherOfThem())
                .addSpellEffect(putAStunCounterOnEitherOfThem());
    }

    private static CardEffect putAStunCounterOnEitherOfThem() {
        return SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.allTargets(), "a creature to receive a stun counter"),
                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.STUN));
    }
}
