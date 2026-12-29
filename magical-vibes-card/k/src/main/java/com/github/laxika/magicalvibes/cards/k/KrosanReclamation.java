package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "JUD", collectorNumber = "122")
public class KrosanReclamation extends Card {

    public KrosanReclamation() {
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(
                Subjects.targetCardsFromTargetPlayersGraveyard(null, 2))
                .alwaysShuffling(Subjects.targetPlayer()));
        addCastingOption(new FlashbackCast("{1}{G}"));
    }
}
