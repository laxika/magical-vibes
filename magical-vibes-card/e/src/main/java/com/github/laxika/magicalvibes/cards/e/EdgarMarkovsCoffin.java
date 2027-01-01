package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;

import java.util.List;

public class EdgarMarkovsCoffin extends Card {

    public EdgarMarkovsCoffin() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                CreateTokenEffect.creature("Vampire", 1, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.VAMPIRE)
                        .withKeywords(Keyword.LIFELINK),
                PutCountersEffect.onSelf(CounterType.BLOODLINE),
                new ConditionalEffect(Conditions.countersOnSourceAtLeast(3, CounterType.BLOODLINE), SequenceEffect.of(
                        RemoveCountersEffect.allFromSelf(CounterType.BLOODLINE),
                        new TransformSelfEffect()))));
    }
}
