package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AttachmentsOnSource;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "PIP", collectorNumber = "83")
@CardRegistration(set = "PIP", collectorNumber = "402")
@CardRegistration(set = "PIP", collectorNumber = "611")
@CardRegistration(set = "PIP", collectorNumber = "930")
public class StrongBack extends Card {

    private static final TargetPredicate ENCHANTED_CREATURE =
            TargetPredicates.permanents(new PermanentIsHostOfSourceAuraPredicate());

    public StrongBack() {
        Scaled twicePerAttachment = new Scaled(new AttachmentsOnSource(true, true), 2);
        target(TargetFilters.creature())
                .addStaticEffect(ModifyCostForTargetingEffect.abilitiesTargeting(
                        ENCHANTED_CREATURE, ActivatedAbilityKind.EQUIP, -3, CostModificationScope.SELF))
                .addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(
                        ENCHANTED_CREATURE, -3, CostModificationScope.SELF).ofSpells(new CardIsAuraPredicate()))
                .addStaticEffect(new AttachedBoostEffect(
                        twicePerAttachment, twicePerAttachment, Subjects.attachedCreature(), true));
    }
}
