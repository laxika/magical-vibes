package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "DKA", collectorNumber = "157")
@CardRegistration(set = "A25", collectorNumber = "240")
@CardRegistration(set = "SLD", collectorNumber = "2160")
@CardRegistration(set = "SIS", collectorNumber = "76")
@CardRegistration(set = "C14", collectorNumber = "300")
@CardRegistration(set = "C18", collectorNumber = "254")
@CardRegistration(set = "CMA", collectorNumber = "255")
public class HauntedFengraf extends Card {

    public HauntedFengraf() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));
        // {3}, {T}, Sacrifice this land: Return a creature card at random from your graveyard to your hand.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(
                        new SacrificeSelfCost(),
                        PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(
                                Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                                "creature cards in your graveyard"))),
                "{3}, {T}, Sacrifice this land: Return a creature card at random from your graveyard to your hand."
        ));
    }
}
