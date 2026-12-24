package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PopulateEffect;

@CardRegistration(set = "RTR", collectorNumber = "123")
@CardRegistration(set = "MM3", collectorNumber = "124")
@CardRegistration(set = "C19", collectorNumber = "162")
public class DruidsDeliverance extends Card {

    public DruidsDeliverance() {
        // Prevent all combat damage that would be dealt to you this turn. Populate.
        addSpellEffect(PreventDamageEffect.toYou().from(new PermanentIsAttackingPredicate()));
        addSpellEffect(new PopulateEffect());
    }
}
