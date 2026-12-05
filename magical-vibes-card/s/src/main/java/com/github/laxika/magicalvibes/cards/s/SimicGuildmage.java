package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MoveCounterFromSourceToTargetCreatureEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "DIS", collectorNumber = "148")
@CardRegistration(set = "RVR", collectorNumber = "223")
public class SimicGuildmage extends Card {

    public SimicGuildmage() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{G}",
                List.of(MoveCounterFromSourceToTargetCreatureEffect.move(CounterType.PLUS_ONE_PLUS_ONE,
                        Subjects.target(0), Subjects.target(1))),
                "{1}{G}: Move a +1/+1 counter from target creature onto another target creature with the same controller.",
                List.of(TargetFilters.creature(), TargetFilters.creature()),
                2,
                2
        ).withMultiTargetConstraint(MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET));

        // Only the Aura is targeted; the new host is chosen as the ability resolves among the other permanents the
        // current host's controller controls that the Aura could enchant, and with none it doesn't move (its ruling).
        PermanentSubject host = Subjects.attachedTo(Subjects.targetDeclaredElsewhere(), new PermanentTruePredicate());
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{U}",
                List.of(DeclareTargetEffect.of(TargetPredicates.permanent()),
                        ChoosePermanentsEffect.exactly(1,
                                        Subjects.except(Subjects.controlledBy(Subjects.controllerOf(host),
                                                new PermanentTruePredicate()), host),
                                        "another permanent with the same controller")
                                .thatCanHost(Subjects.targetDeclaredElsewhere()),
                        new AttachSourceEquipmentToTargetCreatureEffect(Subjects.targetDeclaredElsewhere(),
                                Subjects.thisWay(StepKind.CHOOSE))),
                "{1}{U}: Attach target Aura attached to a permanent to another permanent with the same controller.",
                new PermanentPredicateTargetFilter(new PermanentIsAuraAttachedToPermanentPredicate(),
                        "Target must be an Aura attached to a permanent")
        ));
    }
}
