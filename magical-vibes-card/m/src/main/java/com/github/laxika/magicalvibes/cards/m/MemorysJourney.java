package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ISD", collectorNumber = "66")
public class MemorysJourney extends Card {

    public MemorysJourney() {
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(
                Subjects.targetCardsFromTargetPlayersGraveyard(null, 3))
                .alwaysShuffling(Subjects.targetPlayer()));
        addCastingOption(new FlashbackCast("{G}"));
    }
}
