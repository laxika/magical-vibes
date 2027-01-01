package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NEC", collectorNumber = "1")
@CardRegistration(set = "NEC", collectorNumber = "73")
@CardRegistration(set = "NEC", collectorNumber = "77")
public class ChishiroTheShatteredBlade extends Card {

    public ChishiroTheShatteredBlade() {
        CreateTokenEffect spiritToken = CreateTokenEffect.creature("Spirit", 2, 2, CardColor.RED, CardSubtype.SPIRIT)
                .withKeywords(Keyword.MENACE);

        addTrigger(Triggers.enters(Triggers.AURA_OR_EQUIPMENT, ObjectRelation.YOU_CONTROL), spiritToken);

        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsModifiedPredicate()))));
    }
}
