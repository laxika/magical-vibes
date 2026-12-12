package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "111")
public class PuppetCrafting extends Card {

    public PuppetCrafting() {
        // Enchant artifact or non-Aura enchantment.
        // Enchanted permanent is a Construct creature with base power and toughness 5/5 in addition to its other types.
        target(new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsEnchantmentPredicate(),
                                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.AURA)))))),
                "Target must be an artifact or non-Aura enchantment"))
                .addStaticEffect(new EnchantedPermanentBecomesCreatureEffect(5, 5, null, List.of(CardSubtype.CONSTRUCT)));

        // {4}{G}: Return this card from your graveyard to your hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{4}{G}",
                List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "{4}{G}: Return this card from your graveyard to your hand."
        ));
    }
}
