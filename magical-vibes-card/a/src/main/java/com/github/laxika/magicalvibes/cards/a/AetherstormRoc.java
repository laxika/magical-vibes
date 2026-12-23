package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "3")
@CardRegistration(set = "KLR", collectorNumber = "4")
@CardRegistration(set = "M3C", collectorNumber = "164")
public class AetherstormRoc extends Card {

    private static final PermanentAllOfPredicate DEFENDING_PLAYER_CREATURE =
            new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentControlledByDefendingPlayerPredicate()));

    public AetherstormRoc() {
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.YOU_CONTROL),
                new EnergyCountersEffect(1));

        target(new PermanentPredicateTargetFilter(
                DEFENDING_PLAYER_CREATURE,
                "Target must be a creature defending player controls"), 0, 1)
                .addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay(new PayEnergyCost(2),
                        SequenceEffect.of(
                                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                                new TapPermanentsEffect(Subjects.target(), DEFENDING_PLAYER_CREATURE)))
                        .withPrompt("Pay {E}{E} to put a +1/+1 counter on Aetherstorm Roc and tap up to one target creature?"));
    }
}
