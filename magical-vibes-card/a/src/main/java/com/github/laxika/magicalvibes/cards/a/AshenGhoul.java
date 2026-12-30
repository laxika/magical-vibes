package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.CardsAboveSelfInGraveyard;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "ICE", collectorNumber = "114")
@CardRegistration(set = "ME2", collectorNumber = "78")
public class AshenGhoul extends Card {

    public AshenGhoul() {
        // Haste (keyword from Scryfall)

        // {B}: Return this card from your graveyard to the battlefield. Activate only during your
        // upkeep and only if three or more creature cards are above this card.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{B}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())),
                "{B}: Return this card from your graveyard to the battlefield. Activate only during "
                        + "your upkeep and only if three or more creature cards are above this card.",
                ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP
        ).withActivationCondition(
                new CardsAboveSelfInGraveyard(3, new CardTypePredicate(CardType.CREATURE)),
                "Activate only if three or more creature cards are above this card"));
    }
}
