package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

public class MendTheWilds extends Card {

    public MendTheWilds() {
        addSpellEffect(PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                new CardIsPermanentPredicate(),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
