package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.OfTargetGroup;
import com.github.laxika.magicalvibes.model.amount.TargetManaValue;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "15")
@CardRegistration(set = "HOP", collectorNumber = "5")
@CardRegistration(set = "DMR", collectorNumber = "18")
@CardRegistration(set = "CMD", collectorNumber = "24")
@CardRegistration(set = "C15", collectorNumber = "78")
@CardRegistration(set = "CMA", collectorNumber = "18")
@CardRegistration(set = "CM2", collectorNumber = "33")
public class OrimsThunder extends Card {

    public OrimsThunder() {
        // The two "target" instances are independent (CR 115.3), so the artifact may also be the creature.
        setAllowSharedTargets(true);
        addStaticEffect(new KickerEffect("{R}"));
        target(new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentIsEnchantmentPredicate()
                )),
                "Target must be an artifact or enchantment"
        )).addSpellEffect(new DestroyTargetPermanentEffect());
        targetWhenKicked(TargetFilters.creature(), 0, 0, 1, 1)
                .addSpellEffect(new ConditionalEffect(new Kicked(),
                        DealDamageEffect.toTargetPermanentOfGroup(1, new OfTargetGroup(0, new TargetManaValue()))));
    }
}
