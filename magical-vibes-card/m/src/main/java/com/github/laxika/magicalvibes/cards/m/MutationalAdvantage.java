package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ProliferateEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;

import java.util.Set;

@CardRegistration(set = "PIP", collectorNumber = "111")
@CardRegistration(set = "PIP", collectorNumber = "422")
@CardRegistration(set = "PIP", collectorNumber = "639")
@CardRegistration(set = "PIP", collectorNumber = "950")
@CardRegistration(set = "SLD", collectorNumber = "2454")
public class MutationalAdvantage extends Card {

    public MutationalAdvantage() {
        PermanentHasCountersPredicate hasCounters = new PermanentHasCountersPredicate(CounterType.ANY);
        addSpellEffect(new GrantKeywordEffect(
                Set.of(Keyword.HEXPROOF, Keyword.INDESTRUCTIBLE), Subjects.permanentsYouControl(), hasCounters));
        addSpellEffect(PreventDamageEffect.to(Subjects.controlledBy(Subjects.you(), hasCounters)).lockingInRecipients());
        addSpellEffect(new ProliferateEffect());
    }
}
