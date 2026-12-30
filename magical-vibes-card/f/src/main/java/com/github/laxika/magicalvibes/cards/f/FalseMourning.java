package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "PTK", collectorNumber = "134")
public class FalseMourning extends Card {

    public FalseMourning() {
        addSpellEffect(PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                null,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
