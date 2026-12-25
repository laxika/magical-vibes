package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "DGM", collectorNumber = "122")
@CardRegistration(set = "PIO", collectorNumber = "385")
public class ArmedDangerous extends Card {

    public ArmedDangerous() {
        setAllowSharedTargets(true);

        TargetFilter creature = TargetFilters.creature();
        CardEffect armed = SequenceEffect.of(
                BoostEffect.target(1, 1),
                new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.target()));
        CardEffect dangerous = ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedByAllCreaturesEffect(),
                Subjects.target());

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Armed — Target creature gets +1/+1 and gains double strike until end of turn",
                        armed,
                        creature
                ).withManaCost("{1}{R}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Dangerous — All creatures able to block target creature this turn do so",
                        dangerous,
                        creature
                ).withManaCost("{3}{G}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Fuse — Armed and then Dangerous",
                        List.of(armed, dangerous),
                        List.of(creature, creature)
                ).withManaCost("{4}{G}{R}")
        )));
    }
}
