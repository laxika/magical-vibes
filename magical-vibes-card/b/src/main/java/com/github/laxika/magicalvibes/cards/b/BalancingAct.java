package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LeastAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

@CardRegistration(set = "ODY", collectorNumber = "10")
public class BalancingAct extends Card {

    public BalancingAct() {
        addSpellEffect(ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                new LeastAmongPlayers(new PermanentCount(new PermanentTruePredicate(), CountScope.CONTROLLER)),
                Subjects.allPermanents(), "permanents"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allPermanents(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
        addSpellEffect(DiscardEffect.eachEvaluatedFor(
                LeastAmongPlayers.aboveLeast(new CardsInHand(CountScope.CONTROLLER)), Subjects.eachPlayer()));
    }
}
