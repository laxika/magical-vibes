package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCC", collectorNumber = "5")
@CardRegistration(set = "LCC", collectorNumber = "26")
public class CarmenCruelSkymarcher extends Card {

    public CarmenCruelSkymarcher() {
        // Whenever a player sacrifices a permanent, put a +1/+1 counter on Carmen and you gain 1 life.
        addTrigger(Triggers.sacrificed(null, ObjectRelation.ANY), SequenceEffect.of(
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                new GainLifeEffect(1)
        ));

        // Whenever Carmen attacks, return up to one target permanent card with mana value less than
        // or equal to Carmen's power from your graveyard to the battlefield.
        addTrigger(Triggers.attacks(), new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                new CardAllOfPredicate(List.of(
                        new CardIsPermanentPredicate(),
                        new CardManaValueAtMostSourcePowerPredicate())),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .underControlOf(Subjects.you()));
    }
}
