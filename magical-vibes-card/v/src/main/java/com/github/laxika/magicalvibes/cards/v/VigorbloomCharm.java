package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "160")
public class VigorbloomCharm extends Card {

    public VigorbloomCharm() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target permanent you control gains hexproof and indestructible until end of turn",
                        new GrantKeywordEffect(Set.of(Keyword.HEXPROOF, Keyword.INDESTRUCTIBLE), Subjects.target()),
                        TargetFilters.permanentYouControl()),
                new ChooseOneEffect.ChooseOneOption(
                        "You draw a card and gain 3 life",
                        List.of(new DrawCardEffect(1), new GainLifeEffect(3))),
                new ChooseOneEffect.ChooseOneOption(
                        "Put a +1/+1 counter on target creature you control. Then it fights target creature an opponent controls",
                        List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1), new FightTargetsEffect()),
                        List.of(TargetFilters.creatureYouControl(), TargetFilters.creatureAnOpponentControls()))
        )));
    }
}
