package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryForCardToExileFaceDownAndMayCastOrPutIntoHandEffect;

@CardRegistration(set = "WOE", collectorNumber = "82")
@CardRegistration(set = "WOE", collectorNumber = "336")
public class BeseechTheMirror extends Card {

    public BeseechTheMirror() {
        addStaticEffect(KickerEffect.bargain());
        addSpellEffect(new SearchLibraryForCardToExileFaceDownAndMayCastOrPutIntoHandEffect(4));
    }
}
