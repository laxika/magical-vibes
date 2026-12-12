package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "124")
public class Bloombrute extends Card {

    public Bloombrute() {
        // Whenever you gain life, draw a card. This ability triggers only once each turn.
        addTrigger(Triggers.youGainLife(),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                new DrawCardEffect(1));

        // {4}{G}{W}: Target creature gains trample and lifelink until end of turn.
        addActivatedAbility(new ActivatedAbility(false, "{4}{G}{W}",
                List.of(new GrantKeywordEffect(Set.of(Keyword.TRAMPLE, Keyword.LIFELINK), Subjects.target())),
                "{4}{G}{W}: Target creature gains trample and lifelink until end of turn.",
                TargetFilters.creature()));
    }
}
