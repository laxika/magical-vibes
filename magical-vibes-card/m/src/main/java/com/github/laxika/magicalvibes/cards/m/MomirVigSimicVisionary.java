package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DIS", collectorNumber = "118")
@CardRegistration(set = "V16", collectorNumber = "9")
@CardRegistration(set = "GK2", collectorNumber = "119")
public class MomirVigSimicVisionary extends Card {

    public MomirVigSimicVisionary() {
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardAllOfPredicate(List.of(
                                new CardColorPredicate(CardColor.GREEN),
                                new CardTypePredicate(CardType.CREATURE)))),
                new MayEffect(
                        new SearchLibraryEffect(new CardTypePredicate(CardType.CREATURE),
                                LibrarySearchDestination.TOP_OF_LIBRARY),
                        "Search your library for a creature card?"));
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardAllOfPredicate(List.of(
                                new CardColorPredicate(CardColor.BLUE),
                                new CardTypePredicate(CardType.CREATURE)))),
                new RevealTopCardOfLibraryEffect(Subjects.you()),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(new CardTypePredicate(CardType.CREATURE))));
    }
}
