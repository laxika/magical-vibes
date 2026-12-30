package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;

@CardRegistration(set = "EVE", collectorNumber = "172")
public class Scarecrone extends Card {

    public Scarecrone() {
        // {1}, Sacrifice a Scarecrow: Draw a card.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new SacrificePermanentCost(new PermanentHasSubtypePredicate(CardSubtype.SCARECROW), "Sacrifice a Scarecrow", false),
                        new DrawCardEffect(1)),
                "{1}, Sacrifice a Scarecrow: Draw a card."
        ));

        // {4}, {T}: Return target artifact creature card from your graveyard to the battlefield.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE))))),
                "{4}, {T}: Return target artifact creature card from your graveyard to the battlefield."
        ));
    }
}
