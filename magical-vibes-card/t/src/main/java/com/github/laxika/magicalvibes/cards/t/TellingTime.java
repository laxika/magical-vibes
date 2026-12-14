package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsDistributeEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "10E", collectorNumber = "114")
@CardRegistration(set = "RAV", collectorNumber = "69")
@CardRegistration(set = "MM2", collectorNumber = "61")
@CardRegistration(set = "SLD", collectorNumber = "2157")
@CardRegistration(set = "GK1", collectorNumber = "4")
@CardRegistration(set = "DSC", collectorNumber = "75")
@CardRegistration(set = "C18", collectorNumber = "105")
public class TellingTime extends Card {

    public TellingTime() {
        addSpellEffect(LookAtTopCardsDistributeEffect.oneEach(LookDestination.HAND,
                LookDestination.TOP_OF_LIBRARY, LookDestination.BOTTOM_OF_LIBRARY));
    }
}
