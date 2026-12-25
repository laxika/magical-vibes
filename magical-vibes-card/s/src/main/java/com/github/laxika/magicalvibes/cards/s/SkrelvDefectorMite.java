package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ClearChosenColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantControllerAndPermanentsHexproofFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "33")
@CardRegistration(set = "SLD", collectorNumber = "1926")
public class SkrelvDefectorMite extends Card {

    public SkrelvDefectorMite() {
        addStaticEffect(new CantBlockEffect());
        addStaticEffect(new ToxicEffect(1));

        addActivatedAbility(new ActivatedAbility(true, "{W/P}", List.of(
                new ChooseColorAtResolutionEffect(),
                new GrantKeywordEffect(Keyword.TOXIC, Subjects.target(), new PermanentIsCreaturePredicate()),
                GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(new ToxicEffect(1))),
                GrantControllerAndPermanentsHexproofFromColorsEffect.chosenColor(Subjects.target()),
                ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                        new PermanentNotPredicate(new PermanentHasChosenSpellColorPredicate()),
                        "creatures that aren't the chosen color"), Subjects.target()),
                new ClearChosenColorEffect()
        ), "{W/P}, {T}: Choose a color. Another target creature you control gains toxic 1 and "
                + "hexproof from that color until end of turn. It can't be blocked by creatures of "
                + "that color this turn.", new ControlledPermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate())
                )),
                "Target must be another creature you control")));
    }
}
