package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C13", collectorNumber = "78")
public class FellShepherd extends Card {

    public FellShepherd() {
        // Whenever Fell Shepherd deals combat damage to a player, you may return to your hand
        // all creature cards put into your graveyard from the battlefield this turn.
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new MayEffect(
                PutCardsIntoHandEffect.allFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD)))),
                "Return creature cards to your hand?"));

        // {B}, Sacrifice another creature: Target creature gets -2/-2 until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{B}",
                List.of(
                        SacrificePermanentCost.anotherCreature(),
                        BoostEffect.target(-2, -2)
                ),
                "{B}, Sacrifice another creature: Target creature gets -2/-2 until end of turn.",
                TargetFilters.creature()
        ));
    }
}
