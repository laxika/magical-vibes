package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "138")
public class KonstrariCharm extends Card {

    public KonstrariCharm() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Konstrari Charm deals 6 damage to target creature with flying",
                        DealDamageEffect.toTargetCreature(6, new PermanentHasKeywordPredicate(Keyword.FLYING)),
                        new PermanentPredicateTargetFilter(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentHasKeywordPredicate(Keyword.FLYING))),
                                "Target must be a creature with flying.")),
                new ChooseOneEffect.ChooseOneOption(
                        "Put two +1/+1 counters on target creature. It gains trample until end of turn",
                        SequenceEffect.of(
                                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2),
                                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.target())),
                        TargetFilters.creature()),
                new ChooseOneEffect.ChooseOneOption(
                        "Add {C}{C}{C}",
                        new AwardManaEffect(ManaColor.COLORLESS, 3))
        )));
    }
}
