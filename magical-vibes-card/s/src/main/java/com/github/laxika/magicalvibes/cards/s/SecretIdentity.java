package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "43")
@CardRegistration(set = "OM1", collectorNumber = "42")
public class SecretIdentity extends Card {

    public SecretIdentity() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Conceal — Target creature you control becomes a Citizen with base power and toughness 1/1 and gains hexproof until end of turn",
                        List.of(
                                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                                        GrantSubtypeEffect.becomes(CardSubtype.CITIZEN), Subjects.target()),
                                new SetBasePowerToughnessEffect(1, 1),
                                new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.target())),
                        TargetFilters.creatureYouControl()),
                new ChooseOneEffect.ChooseOneOption(
                        "Reveal — Target creature you control becomes a Hero with base power and toughness 3/4 and gains flying and vigilance until end of turn",
                        List.of(
                                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                                        GrantSubtypeEffect.becomes(CardSubtype.HERO), Subjects.target()),
                                new SetBasePowerToughnessEffect(3, 4),
                                new GrantKeywordEffect(
                                        java.util.Set.of(Keyword.FLYING, Keyword.VIGILANCE), Subjects.target())),
                        TargetFilters.creatureYouControl())
        )));
    }
}
