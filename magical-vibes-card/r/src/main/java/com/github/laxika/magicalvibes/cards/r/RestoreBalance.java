package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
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
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "38")
@CardRegistration(set = "TSR", collectorNumber = "36")
public class RestoreBalance extends Card {

    public RestoreBalance() {
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{W}",
                List.of(),
                "Suspend 6\u2014{W}",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withSuspendsSourceFromHand(6));
        addSpellEffect(ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                new LeastAmongPlayers(new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER)),
                Subjects.allLands(), "lands"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allLands(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
        addSpellEffect(ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                new LeastAmongPlayers(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)),
                Subjects.allCreatures(), "creatures"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allCreatures(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
        addSpellEffect(DiscardEffect.eachEvaluatedFor(
                LeastAmongPlayers.aboveLeast(new CardsInHand(CountScope.CONTROLLER)), Subjects.eachPlayer()));
    }
}
