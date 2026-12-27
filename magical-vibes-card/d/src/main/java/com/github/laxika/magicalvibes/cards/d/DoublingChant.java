package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "M12", collectorNumber = "170")
public class DoublingChant extends Card {

    public DoublingChant() {
        // For each creature you control, you may search your library for a creature card with the
        // same name as that creature. Put those cards onto the battlefield, then shuffle.
        addSpellEffect(SearchLibraryEffect.sameNameAsEach(
                Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()),
                true, new CardTypePredicate(CardType.CREATURE), LibrarySearchDestination.BATTLEFIELD));
    }
}
