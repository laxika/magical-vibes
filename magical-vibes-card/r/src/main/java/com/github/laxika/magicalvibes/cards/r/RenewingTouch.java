package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "P02", collectorNumber = "143")
@CardRegistration(set = "S99", collectorNumber = "140")
public class RenewingTouch extends Card {

    public RenewingTouch() {
        // Shuffle any number of target creature cards from your graveyard into your library.
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(
                Subjects.anyNumberOfTargetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .alwaysShuffling(Subjects.you()));
    }
}
