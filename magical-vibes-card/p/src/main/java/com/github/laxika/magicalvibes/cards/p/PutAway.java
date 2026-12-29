package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SHM", collectorNumber = "48")
public class PutAway extends Card {

    public PutAway() {
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(new MayEffect(PutCardsIntoLibraryEffect.shuffledIn(
                        Subjects.targetGraveyardCards(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1))
                        .alwaysShuffling(Subjects.you()),
                "Shuffle the target cards from your graveyard into your library?"));
    }
}
