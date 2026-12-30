package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "EMA", collectorNumber = "200")
@CardRegistration(set = "2X2", collectorNumber = "210")
@CardRegistration(set = "LTC", collectorNumber = "266")
@CardRegistration(set = "ZNC", collectorNumber = "90")
@CardRegistration(set = "E01", collectorNumber = "84")
public class ExtractFromDarkness extends Card {

    public ExtractFromDarkness() {
        // Each player mills two cards.
        addSpellEffect(new MillEffect(2, Subjects.eachPlayer()));
        // Then put a creature card from a graveyard onto the battlefield under your control.
        addSpellEffect(PutCardsOntoBattlefieldEffect.oneOf(Subjects.cardsInGraveyards(
                Subjects.eachPlayer(),
                new CardTypePredicate(CardType.CREATURE))));
    }
}
