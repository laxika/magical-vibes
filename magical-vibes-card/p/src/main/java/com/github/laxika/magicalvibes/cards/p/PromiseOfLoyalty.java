package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanHaveCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "249")
@CardRegistration(set = "SOC", collectorNumber = "161")
@CardRegistration(set = "MSC", collectorNumber = "142")
@CardRegistration(set = "MSC", collectorNumber = "319")
@CardRegistration(set = "MOC", collectorNumber = "200")
@CardRegistration(set = "C21", collectorNumber = "21")
@CardRegistration(set = "MKC", collectorNumber = "79")
@CardRegistration(set = "BLC", collectorNumber = "148")
public class PromiseOfLoyalty extends Card {

    public PromiseOfLoyalty() {
        // Each player must put the counter on a creature if able (its ruling); the rest of their creatures go.
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentCanHaveCountersPredicate(CounterType.VOW)))),
                "a creature to put a vow counter on"));
        addSpellEffect(new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.VOW));
        addSpellEffect(new SacrificeSelfEffect(Subjects.except(Subjects.allCreatures(),
                Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
        addSpellEffect(CreaturesCantAttackControllerUntilNextTurnEffect.creaturesWhileTheyHave(
                Subjects.thisWay(StepKind.CHOOSE), Subjects.you(), true, CounterType.VOW));
    }
}
