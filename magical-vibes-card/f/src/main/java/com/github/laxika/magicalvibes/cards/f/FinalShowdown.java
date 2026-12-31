package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "11")
@CardRegistration(set = "MAR", collectorNumber = "45")
public class FinalShowdown extends Card {

    public FinalShowdown() {
        addCastingCost(new SpreeAdditionalManaCost(List.of("{1}", "{1}", "{3}{W}{W}")));
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "All creatures lose all abilities until end of turn",
                        new LosesAllAbilitiesEffect(Subjects.otherCreatures(), Duration.UNTIL_END_OF_TURN)),
                new ChooseOneEffect.ChooseOneOption(
                        "Choose a creature you control. It gains indestructible until end of turn",
                        SequenceEffect.of(
                                ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature you control"),
                                new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.thisWay(StepKind.CHOOSE)))),
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy all creatures",
                        DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate()))
        )));
    }
}
