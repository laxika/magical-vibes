package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MSC", collectorNumber = "29")
@CardRegistration(set = "MSC", collectorNumber = "328")
public class ExtractPower extends Card {

    public ExtractPower() {
        // Look at the top card of each player's library, then exile those cards face down. You may play them
        // without paying their mana costs for as long as they remain exiled.
        addSpellEffect(new ExileTopCardMayPlayThisTurnEffect(1, true)
                .fromLibraryOf(Subjects.eachPlayer())
                .exiledFaceDown()
                .until(Duration.PERMANENT));
    }
}
