package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "P02", collectorNumber = "145")
public class Salvage extends Card {

    public Salvage() {
        // Put target card from your graveyard on top of your library.
        addSpellEffect(PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                null,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
