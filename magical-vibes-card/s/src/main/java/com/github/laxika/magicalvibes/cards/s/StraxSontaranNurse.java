package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "160")
@CardRegistration(set = "WHO", collectorNumber = "444")
@CardRegistration(set = "WHO", collectorNumber = "765")
@CardRegistration(set = "WHO", collectorNumber = "1035")
public class StraxSontaranNurse extends Card {

    public StraxSontaranNurse() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(
                        new SacrificePermanentCost(new PermanentIsArtifactPredicate(), "an artifact"),
                        new ChoosePlayerAtRandomEffect(Subjects.eachPlayer()),
                        QueueReflexiveAbilityEffect.aboutPlayer(
                                FightEffect.fightsTarget(Subjects.source(), new PermanentAllOfPredicate(List.of(
                                        new PermanentControlledByTriggeringPlayerPredicate(),
                                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())))),
                                Subjects.playersThisWay(StepKind.CHOOSE))),
                "{2}, {T}, Sacrifice an artifact: Choose a player at random. When you do, Strax fights another target creature that player controls."
        ));

        addTrigger(Triggers.dealsDamageToCreature(),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
    }
}
