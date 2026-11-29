package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalCounterToTriggeringCreatureSpellEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIN", collectorNumber = "208")
@CardRegistration(set = "FIN", collectorNumber = "345")
@CardRegistration(set = "FIN", collectorNumber = "474")
public class TorgalAFineHound extends Card {

    public TorgalAFineHound() {
        PermanentHasAnySubtypePredicate dogsAndWolves = new PermanentHasAnySubtypePredicate(
                Set.of(CardSubtype.DOG, CardSubtype.WOLF));
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardSubtypePredicate(CardSubtype.HUMAN))))
                        .nthThisTurn(1),
                new GrantAdditionalCounterToTriggeringCreatureSpellEffect(CounterType.PLUS_ONE_PLUS_ONE,
                        new PermanentCount(dogsAndWolves, CountScope.CONTROLLER), true));

        addActivatedAbility(ManaAbilities.tapForAnyColor());
    }
}
