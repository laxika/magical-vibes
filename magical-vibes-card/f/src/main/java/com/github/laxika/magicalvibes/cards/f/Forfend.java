package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "MOR", collectorNumber = "10")
public class Forfend extends Card {

    public Forfend() {
        // Prevent all damage that would be dealt to creatures this turn.
        addSpellEffect(PreventDamageEffect.to(Subjects.allCreatures()));
    }
}
