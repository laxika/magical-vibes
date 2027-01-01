package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


/**
 * Hanweir, the Writhing Township — meld result of Hanweir Battlements and Hanweir Garrison.
 * Trample and Haste are loaded from Scryfall.
 */
@CardRegistration(set = "INR", collectorNumber = "157b")
public class HanweirTheWrithingTownship extends Card {

    public HanweirTheWrithingTownship() {
        // Whenever this creature attacks, create two 3/2 colorless Eldrazi Horror creature tokens
        // that are tapped and attacking.
        addTrigger(Triggers.attacks(),
                CreateTokenEffect.colorlessCreature("Eldrazi Horror", 3, 2, CardSubtype.ELDRAZI, CardSubtype.HORROR)
                        .withAmount(2).tappedAndAttacking());
    }
}
