package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "6")
public class FateshaperAspirant extends Card {

    public FateshaperAspirant() {
        var legendaryCard = new CardSupertypePredicate(CardSupertype.LEGENDARY);

        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target legendary card from your graveyard to your hand",
                        PutCardsIntoHandEffect.targetFromYourGraveyard(legendaryCard)),
                new ChooseOneEffect.ChooseOneOption(
                        "Put a +1/+1 counter on target creature. It gains vigilance and indestructible until end of turn",
                        SequenceEffect.of(
                                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1),
                                new GrantKeywordEffect(Set.of(Keyword.VIGILANCE, Keyword.INDESTRUCTIBLE), Subjects.target())),
                        TargetFilters.creature())
        ))));
    }
}
