package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "9ED", collectorNumber = "137")
@CardRegistration(set = "CHR", collectorNumber = "35")
@CardRegistration(set = "LEG", collectorNumber = "104")
@CardRegistration(set = "A25", collectorNumber = "92")
public class HellsCaretaker extends Card {

    public HellsCaretaker() {
        // {T}, Sacrifice a creature: Return target creature card from your graveyard to the battlefield.
        // Activate only during your upkeep.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(SacrificePermanentCost.creature(),
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                                CardType.CREATURE))),
                "{T}, Sacrifice a creature: Return target creature card from your graveyard to the battlefield. Activate only during your upkeep.",
                ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP
        ));
    }
}
