package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileFaceDownPileEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "124")
@CardRegistration(set = "MKM", collectorNumber = "307")
public class ExposeTheCulprit extends Card {

    public ExposeTheCulprit() {
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Turn target face-down creature face up",
                        TurnSourceFaceUpEffect.ofTarget(),
                        new PermanentPredicateTargetFilter(new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(), new PermanentIsFaceDownPredicate())),
                                "Target must be a face-down creature")),
                new ChooseOneEffect.ChooseOneOption(
                        "Exile any number of face-up creatures you control with disguise in a face-down pile, shuffle that pile, then cloak them",
                        SequenceEffect.of(
                                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.you(),
                                                new PermanentAllOfPredicate(List.of(
                                                        new PermanentIsCreaturePredicate(),
                                                        new PermanentNotPredicate(new PermanentIsFaceDownPredicate()),
                                                        new PermanentHasKeywordPredicate(Keyword.DISGUISE)))),
                                        "any number of face-up creatures you control with disguise"),
                                ExileFaceDownPileEffect.thenCloak(new ExileFaceDownPileEffect.PermanentsAndTopCards(
                                        Subjects.thisWay(StepKind.CHOOSE), 0))))
        )));
    }
}
