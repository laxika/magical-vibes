package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "ZEN", collectorNumber = "179")
@CardRegistration(set = "CMD", collectorNumber = "168")
@CardRegistration(set = "C17", collectorNumber = "157")
@CardRegistration(set = "CM2", collectorNumber = "142")
public class RelicCrush extends Card {

    public RelicCrush() {
        DestroyTargetPermanentEffect destroy = new DestroyTargetPermanentEffect();
        target(artifactOrEnchantmentFilter("First target must be an artifact or enchantment"))
                .addSpellEffect(destroy);
        target(artifactOrEnchantmentFilter("Second target must be an artifact or enchantment"), 0, 1)
                .bindEffect(destroy);
    }

    private static PermanentPredicateTargetFilter artifactOrEnchantmentFilter(String description) {
        return new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentIsEnchantmentPredicate()
                )),
                description
        );
    }
}
