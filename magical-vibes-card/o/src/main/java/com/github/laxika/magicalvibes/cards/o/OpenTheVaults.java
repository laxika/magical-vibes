package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "M10", collectorNumber = "21")
@CardRegistration(set = "2XM", collectorNumber = "24")
@CardRegistration(set = "C15", collectorNumber = "77")
@CardRegistration(set = "C16", collectorNumber = "72")
@CardRegistration(set = "PIP", collectorNumber = "168")
@CardRegistration(set = "PIP", collectorNumber = "455")
@CardRegistration(set = "PIP", collectorNumber = "696")
@CardRegistration(set = "PIP", collectorNumber = "983")
public class OpenTheVaults extends Card {

    public OpenTheVaults() {
        // Return all artifact and enchantment cards from all graveyards to the battlefield
        // under their owners' control.
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsInGraveyards(
                Subjects.eachPlayer(),
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.ENCHANTMENT))))));
    }
}
