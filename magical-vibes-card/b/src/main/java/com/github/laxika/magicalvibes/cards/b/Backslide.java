package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.TurnFaceDownEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasMorphAbilityPredicate;

@CardRegistration(set = "ONS", collectorNumber = "70")
public class Backslide extends Card {

    public Backslide() {
        addSpellEffect(TurnFaceDownEffect.target(new PermanentHasMorphAbilityPredicate()));
        addCycling("{U}");
    }
}
