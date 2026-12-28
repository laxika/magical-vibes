package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "C18", collectorNumber = "26")
public class SaheelisDirective extends Card {

    public SaheelisDirective() {
        addSpellEffect(new LookAtTopCardsEffect(new XValue(), new XValue(), new CardTypePredicate(CardType.ARTIFACT),
                LookDestination.GRAVEYARD, true, LibrarySearchDestination.BATTLEFIELD, true)
                .withManaValueAtMost(new XValue()));
    }
}
