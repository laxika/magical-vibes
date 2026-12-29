package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "BOK", collectorNumber = "53")
@CardRegistration(set = "UMA", collectorNumber = "74")
public class StreamOfConsciousness extends Card {

    public StreamOfConsciousness() {
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(
                Subjects.targetCardsFromTargetPlayersGraveyard(null, 4))
                .alwaysShuffling(Subjects.targetPlayer()));
    }
}
