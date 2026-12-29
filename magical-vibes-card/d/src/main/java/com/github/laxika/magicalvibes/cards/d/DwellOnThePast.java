package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TOR", collectorNumber = "124")
public class DwellOnThePast extends Card {

    public DwellOnThePast() {
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(
                Subjects.targetCardsFromTargetPlayersGraveyard(null, 4))
                .alwaysShuffling(Subjects.targetPlayer()));
    }
}
