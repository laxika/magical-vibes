package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MBS", collectorNumber = "6")
public class FranticSalvage extends Card {

    public FranticSalvage() {
        addSpellEffect(PutCardsIntoLibraryEffect.onTop(
                Subjects.anyNumberOfTargetGraveyardCards(new CardTypePredicate(CardType.ARTIFACT),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
        addSpellEffect(new DrawCardEffect());
    }
}
