package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "HOU", collectorNumber = "165")
@CardRegistration(set = "AKR", collectorNumber = "276")
@CardRegistration(set = "MSC", collectorNumber = "206")
@CardRegistration(set = "MSC", collectorNumber = "443")
@CardRegistration(set = "SLD", collectorNumber = "2030")
@CardRegistration(set = "NEC", collectorNumber = "154")
@CardRegistration(set = "M3C", collectorNumber = "300")
public class MirageMirror extends Card {

    public MirageMirror() {
        // {2}: This artifact becomes a copy of target artifact, creature, enchantment, or land until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(BecomeCopyOfSubjectEffect.of(Subjects.target()).untilEndOfTurn()),
                "{2}: This artifact becomes a copy of target artifact, creature, enchantment, or land until end of turn.",
                new PermanentPredicateTargetFilter(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsEnchantmentPredicate(),
                                new PermanentIsLandPredicate()
                        )),
                        "Target must be an artifact, creature, enchantment, or land"
                )
        ));
    }
}
