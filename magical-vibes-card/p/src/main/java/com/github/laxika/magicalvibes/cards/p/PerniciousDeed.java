package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostXPredicate;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "114")
@CardRegistration(set = "A25", collectorNumber = "212")
@CardRegistration(set = "SLD", collectorNumber = "1777")
public class PerniciousDeed extends Card {

    public PerniciousDeed() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{X}",
                List.of(
                        new SacrificeSelfCost(),
                        DestroyTargetPermanentEffect.all(new PermanentAllOfPredicate(List.of(
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsArtifactPredicate(),
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentIsEnchantmentPredicate()
                                )),
                                new PermanentManaValueAtMostXPredicate()
                        )))
                ),
                "{X}, Sacrifice this enchantment: Destroy each artifact, creature, and enchantment with mana value X or less."
        ));
    }
}
