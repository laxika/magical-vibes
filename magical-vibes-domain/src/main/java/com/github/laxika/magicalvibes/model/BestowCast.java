package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

public record BestowCast(ManaCastingCost mana, List<CostEffect> costs) implements CastingOption {

    public BestowCast(String manaCost) {
        this(new ManaCastingCost(manaCost), List.of());
    }

    /**
     * The spell a bestow cast puts on the stack: a mutable copy of {@code source} that is an Aura enchantment with
     * enchant creature and no creature type or power and toughness (CR 702.103b).
     */
    public static Card auraSpellCopy(Card source) {
        Card card = source.createRuntimeCopy();
        card.setType(CardType.ENCHANTMENT);
        card.setAdditionalTypes(Set.of());
        card.setSubtypes(List.of(CardSubtype.AURA));
        card.setPower(null);
        card.setToughness(null);
        card.target(TargetFilters.creature());
        return card;
    }
}
