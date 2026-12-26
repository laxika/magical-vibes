package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MorphicTideEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "10E", collectorNumber = "248")
@CardRegistration(set = "M10", collectorNumber = "163")
@CardRegistration(set = "RAV", collectorNumber = "150")
public class WarpWorld extends Card {

    public WarpWorld() {
        // Every player's artifacts, creatures and lands enter together; then every player's enchantments, Auras and
        // non-Auras together, each Aura enchanting something already there (the card's rulings).
        addSpellEffect(new MorphicTideEffect(Subjects.eachPlayer()));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.ARTIFACT), new CardTypePredicate(CardType.CREATURE),
                new CardTypePredicate(CardType.LAND))))));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(
                new CardTypePredicate(CardType.ENCHANTMENT))));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottom(Subjects.revealedThisWay()));
    }
}
