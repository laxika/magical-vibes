package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIC", collectorNumber = "42")
@CardRegistration(set = "FIC", collectorNumber = "197")
public class SummonValefor extends Card {

    public SummonValefor() {
        // I — Each opponent chooses a creature with the greatest mana value among creatures they control. Return
        // those creatures to their owners' hands. The next opponent in turn order chooses first (its ruling).
        PermanentIsCreaturePredicate creature = new PermanentIsCreaturePredicate();
        addTrigger(Triggers.chapter(1),
                ChoosePermanentsEffect.eachChoosesOne(Subjects.eachOpponent(),
                                Subjects.controlledBy(Subjects.eachOpponent(), new PermanentAllOfPredicate(List.of(
                                        creature,
                                        new PermanentHasGreatestManaValueAmongControllerPermanentsPredicate(creature)))),
                                "a creature with the greatest mana value among creatures")
                        .startingWith(ChoosePermanentsEffect.FirstChooser.NEXT_OPPONENT),
                new ReturnToHandEffect(Subjects.thisWay(StepKind.CHOOSE)));

        for (int chapter : Set.of(2, 3, 4)) {
            addTrigger(Triggers.chapter(chapter),
                    new TapPermanentsEffect(Subjects.target()),
                    new PutCountersEffect(CounterType.STUN));
            setSagaChapterTargetFilter(chapter, Set.of(TargetFilters.creature()));
        }
    }
}
