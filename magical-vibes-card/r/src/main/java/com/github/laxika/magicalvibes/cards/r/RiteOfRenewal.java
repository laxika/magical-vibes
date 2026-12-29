package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "TDM", collectorNumber = "153")
public class RiteOfRenewal extends Card {

    public RiteOfRenewal() {
        addSpellEffect(new ReturnTargetCardsFromGraveyardToHandEffect(
                new CardIsPermanentPredicate(), 2));
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(
                Subjects.targetCardsFromTargetPlayersGraveyard(null, 4))
                .alwaysShuffling(Subjects.targetPlayer()));
        addSpellEffect(new ExileSpellEffect());
    }
}
