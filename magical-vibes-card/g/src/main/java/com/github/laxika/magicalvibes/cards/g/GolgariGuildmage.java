package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "248")
@CardRegistration(set = "RVR", collectorNumber = "188")
@CardRegistration(set = "C13", collectorNumber = "229")
@CardRegistration(set = "CMD", collectorNumber = "201")
public class GolgariGuildmage extends Card {

    public GolgariGuildmage() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}{B}",
                List.of(
                        SacrificePermanentCost.creature(),
                        PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))),
                "{4}{B}, Sacrifice a creature: Return target creature card from your graveyard to your hand."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}{G}",
                List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE)),
                "{4}{G}: Put a +1/+1 counter on target creature.",
                TargetFilters.creature()
        ));
    }
}
