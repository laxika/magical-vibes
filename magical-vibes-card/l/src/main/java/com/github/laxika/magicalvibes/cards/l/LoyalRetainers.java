package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;

@CardRegistration(set = "PTK", collectorNumber = "12")
@CardRegistration(set = "ME3", collectorNumber = "20")
@CardRegistration(set = "MP2", collectorNumber = "4")
@CardRegistration(set = "MSC", collectorNumber = "136")
@CardRegistration(set = "MSC", collectorNumber = "313")
@CardRegistration(set = "CMM", collectorNumber = "39")
@CardRegistration(set = "CMM", collectorNumber = "465")
public class LoyalRetainers extends Card {

    public LoyalRetainers() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new SacrificeSelfCost(), PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                        new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardSupertypePredicate(CardSupertype.LEGENDARY))))),
                "Sacrifice Loyal Retainers: Return target legendary creature card from your graveyard to the battlefield. Activate only during your turn, before attackers are declared.",
                ActivationTimingRestriction.ONLY_BEFORE_ATTACKERS_DECLARED
        ));
    }
}
