package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSH", collectorNumber = "170")
public class HellcatUndyingVigilante extends Card {

    public HellcatUndyingVigilante() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                        .withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1),
                new LosesAllAbilitiesEffect(Subjects.returnedThisResolution(), Duration.PERMANENT),
                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT));
    }
}
