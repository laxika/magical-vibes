package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ATQ", collectorNumber = "8")
public class DrafnasRestoration extends Card {

    public DrafnasRestoration() {
        addSpellEffect(DeclareTargetEffect.of(TargetPredicates.player()));
        addSpellEffect(PutCardsIntoLibraryEffect.onTop(
                Subjects.anyNumberOfTargetCardsFromTargetPlayersGraveyard(new CardTypePredicate(CardType.ARTIFACT)))
                .arrangedBy(Subjects.you()));
    }
}
