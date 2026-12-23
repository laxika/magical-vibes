package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "WOE", collectorNumber = "190")
@CardRegistration(set = "WOE", collectorNumber = "359")
public class ThunderousDebut extends Card {

    public ThunderousDebut() {
        addStaticEffect(KickerEffect.bargain());

        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        LookAtTopCardsEffect toHand = new LookAtTopCardsEffect(
                new Fixed(20), new Fixed(2), creature,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.HAND, true);
        LookAtTopCardsEffect toBattlefield = new LookAtTopCardsEffect(
                new Fixed(20), new Fixed(2), creature,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                LibrarySearchDestination.BATTLEFIELD, true);
        addSpellEffect(new ConditionalReplacementEffect(
                new Kicked(), toHand, toBattlefield));
        addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
