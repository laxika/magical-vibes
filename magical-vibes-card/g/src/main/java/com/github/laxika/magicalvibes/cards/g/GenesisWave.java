package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "SOM", collectorNumber = "122")
@CardRegistration(set = "IMA", collectorNumber = "164")
@CardRegistration(set = "FDN", collectorNumber = "221")
@CardRegistration(set = "FDN", collectorNumber = "334")
@CardRegistration(set = "FDN", collectorNumber = "396")
@CardRegistration(set = "LTC", collectorNumber = "245")
public class GenesisWave extends Card {

    public GenesisWave() {
        addSpellEffect(new LookAtTopCardsEffect(new XValue(), new XValue(), new CardIsPermanentPredicate(),
                LookDestination.GRAVEYARD, true, LibrarySearchDestination.BATTLEFIELD, true)
                .withManaValueAtMost(new XValue()));
    }
}
