package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "32")
@CardRegistration(set = "MSC", collectorNumber = "331")
public class HelmutZemoMastermind extends Card {

    public HelmutZemoMastermind() {
        addTrigger(Triggers.attacks(), CastCardEffect.of(Subjects.targetCard(
                        new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                new CardManaValueAtMostSourcePowerPredicate())),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .exilingInsteadOfGraveyard()
                .ifCast(PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)));
    }
}
