package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CounteredSpellDestination;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "GRN", collectorNumber = "35")
@CardRegistration(set = "MID", collectorNumber = "48")
@CardRegistration(set = "DBL", collectorNumber = "48")
public class DeviousCoverUp extends Card {

    public DeviousCoverUp() {
        addSpellEffect(new CounterSpellEffect(CounteredSpellDestination.EXILE));
        addSpellEffect(new MayEffect(PutCardsIntoLibraryEffect.shuffledIn(
                        Subjects.targetGraveyardCards(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 4))
                        .alwaysShuffling(Subjects.you()),
                "Shuffle the target cards from your graveyard into your library?"));
    }
}
