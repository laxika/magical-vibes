package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "VIS", collectorNumber = "13")
@CardRegistration(set = "DDL", collectorNumber = "30")
@CardRegistration(set = "UMA", collectorNumber = "26")
public class MiraculousRecovery extends Card {

    public MiraculousRecovery() {
        // Return target creature card from your graveyard to the battlefield. Put a +1/+1 counter on it.
        addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(new CardTypePredicate(CardType.CREATURE))
                .targetGraveyard(true)
                .build());
        addSpellEffect(new PutCountersEffect(Subjects.returned(), CounterType.PLUS_ONE_PLUS_ONE));
    }
}
