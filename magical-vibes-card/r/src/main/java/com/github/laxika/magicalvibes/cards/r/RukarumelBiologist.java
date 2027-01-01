package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantChosenSubtypeToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "CMM", collectorNumber = "711")
@CardRegistration(set = "CMM", collectorNumber = "776")
public class RukarumelBiologist extends Card {

    public RukarumelBiologist() {
        addStaticEffect(new ChooseSubtypeOnEnterEffect());

        addStaticEffect(new GrantChosenSubtypeToOwnCreaturesEffect(
                true,
                Subjects.creaturesYouControl(),
                new PermanentAnyOfPredicate(List.of(
                        new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                        new PermanentHasSubtypePredicate(CardSubtype.SLIVER)
                ))));
        addStaticEffect(new GrantChosenSubtypeToOwnCreaturesEffect(
                false,
                Subjects.permanentsYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SLIVER)));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(CreateTokenEffect.colorlessCreature("Sliver", 1, 1, CardSubtype.SLIVER)),
                "{3}, {T}: Create a 1/1 colorless Sliver creature token."
        ));
    }
}
