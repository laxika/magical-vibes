package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SHM", collectorNumber = "40")
public class IslebackSpawn extends Card {

    public IslebackSpawn() {
        // Shroud is auto-loaded from Scryfall keywords.
        // This creature gets +4/+8 as long as a library has twenty or fewer cards in it.
        addStaticEffect(new ConditionalEffect(Conditions.anyPlayer(Conditions.cardsInLibraryAtMost(20)), new StaticBoostEffect(4, 8, Subjects.source())));
    }
}
