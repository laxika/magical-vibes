package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

/** Hustle // Bustle, a split spell with one mode for each half. */
@CardRegistration(set = "MKM", collectorNumber = "249")
public class HustleBustle extends Card {

    public HustleBustle() {
        List<CardEffect> bustle = List.of(
                BoostEffect.creaturesYouControl(2, 2),
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.otherCreaturesYouControl()),
                new MayEffect(SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(), new PermanentIsFaceDownPredicate()))),
                                "a face-down creature you control"),
                        new TurnSourceFaceUpEffect(Subjects.thisWay(StepKind.CHOOSE))),
                        "Turn a creature you control face up?"));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Hustle - Target creature attacks or blocks this turn if able",
                        SequenceEffect.of(
                                ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target()),
                                ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(),
                                        Subjects.target())),
                        TargetFilters.creature()
                ).withManaCost("{U/R}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Bustle - Creatures you control get +2/+2 and gain trample until end of turn. You may turn a creature you control face up",
                        bustle
                ).withManaCost("{4}{R/G}{R/G}")
        )));
    }
}
