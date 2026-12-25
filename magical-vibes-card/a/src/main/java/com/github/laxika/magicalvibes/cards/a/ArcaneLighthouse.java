package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CantHaveOrGainKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "C14", collectorNumber = "59")
@CardRegistration(set = "MB2", collectorNumber = "102")
@CardRegistration(set = "SOC", collectorNumber = "361")
@CardRegistration(set = "CM2", collectorNumber = "233")
public class ArcaneLighthouse extends Card {

    public ArcaneLighthouse() {
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new RemoveKeywordEffect(Keyword.HEXPROOF, Subjects.creaturesYourOpponentsControl()),
                        new RemoveKeywordEffect(Keyword.SHROUD, Subjects.creaturesYourOpponentsControl()),
                        GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                                new CantHaveOrGainKeywordEffect(Keyword.HEXPROOF), Subjects.creaturesYourOpponentsControl()),
                        GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                                new CantHaveOrGainKeywordEffect(Keyword.SHROUD), Subjects.creaturesYourOpponentsControl())),
                "{1}, {T}: Until end of turn, creatures your opponents control lose hexproof and shroud "
                        + "and can't have hexproof or shroud."
        ));
    }
}
