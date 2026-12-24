package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "AVR", collectorNumber = "104")
public class GloomSurgeon extends Card {

    public GloomSurgeon() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).combatOnly().andThen(PreventionRider.of(
                ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), new EventValue())).countingUnpreventable()));
    }
}
