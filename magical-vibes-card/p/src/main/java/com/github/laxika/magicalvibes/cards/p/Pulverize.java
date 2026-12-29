package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "207")
public class Pulverize extends Card {

    public Pulverize() {
        // You may sacrifice two Mountains rather than pay this spell's mana cost.
        addCastingOption(new AlternateHandCast(List.of(
                SacrificePermanentCost.of(2, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN), "Mountains"))));

        // Destroy all artifacts.
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentIsArtifactPredicate()));
    }
}
