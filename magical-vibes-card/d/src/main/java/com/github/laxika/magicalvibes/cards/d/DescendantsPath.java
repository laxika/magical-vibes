package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AVR", collectorNumber = "173")
@CardRegistration(set = "SLD", collectorNumber = "1183")
@CardRegistration(set = "TLE", collectorNumber = "167")
@CardRegistration(set = "LCC", collectorNumber = "238")
public class DescendantsPath extends Card {

    public DescendantsPath() {
        // At the beginning of your upkeep, reveal the top card of your library. If it's a creature
        // card that shares a creature type with a creature you control, you may cast it without
        // paying its mana cost. If you don't cast it, put it on the bottom of your library.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new RevealTopCardOfLibraryEffect(Subjects.you()),
                CastCardEffect.of(Subjects.revealedThisWay(), new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardSharesCreatureTypeWithPermanentsPredicate(Subjects.creaturesYouControl()))))
                        .withoutPayingItsManaCost(),
                PutCardsIntoLibraryEffect.onBottom(Subjects.revealedThisWay()));
    }
}
