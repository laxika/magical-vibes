package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FEM", collectorNumber = "64")
@CardRegistration(set = "FEM", collectorNumber = "132")
public class RaidingParty extends Card {

    public RaidingParty() {
        PermanentSubject plains = Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(
                new PermanentIsLandPredicate(), new PermanentHasSubtypePredicate(CardSubtype.PLAINS))));

        addStaticEffect(TargetingRestrictionEffect.fromSourceColors(Set.of(CardColor.WHITE)));
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new SacrificePermanentCost(new PermanentHasSubtypePredicate(CardSubtype.ORC),
                                "Sacrifice an Orc"),
                        ChoosePermanentsEffect.eachChoosesAnyNumber(Subjects.eachPlayer(),
                                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentColorInPredicate(Set.of(CardColor.WHITE)),
                                        new PermanentNotPredicate(new PermanentIsTappedPredicate())))),
                                "any number of untapped white creatures to tap"),
                        new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE))
                                .tappedBy(Subjects.controllerOf(Subjects.thisWay(StepKind.CHOOSE))),
                        ChoosePermanentsEffect.eachChoosesUpToOf(Subjects.eachPlayer(),
                                new Scaled(new AmountThisWay(StepKind.TAP).controlledByYou(), 2), plains,
                                "Plains that won't be destroyed").countedForEachChooser(),
                        new DestroyTargetPermanentEffect(Subjects.except(plains, Subjects.thisWay(StepKind.CHOOSE)))
                ),
                "Sacrifice an Orc: Each player may tap any number of untapped white creatures they control. For each creature tapped this way, that player chooses up to two Plains. Then destroy all Plains that weren't chosen this way by any player."
        ));
    }
}
