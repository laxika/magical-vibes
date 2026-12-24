package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LEG", collectorNumber = "77")
public class Silhouette extends Card {

    public Silhouette() {
        target(TargetFilters.creature()).addSpellEffect(PreventDamageEffect.allToTargetCreatures().where(DamageMatch.Relation.TARGETS_RECIPIENT));
    }
}
