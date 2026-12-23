package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "PIP", collectorNumber = "14")
@CardRegistration(set = "PIP", collectorNumber = "366")
@CardRegistration(set = "PIP", collectorNumber = "542")
@CardRegistration(set = "PIP", collectorNumber = "894")
public class CodsworthHandyHelper extends Card {

    public CodsworthHandyHelper() {
        addStaticEffect(new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessPays(2)),
                Subjects.permanentsYouControl(),
                new PermanentIsCommanderPredicate()));
        addStaticEffect(new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessPays(2)), Subjects.source(),
                new PermanentIsCommanderPredicate()));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardRestrictedManaEffect(
                        ManaColor.WHITE,
                        2,
                        new ManaRestriction.SubtypeSpellOnly(Set.of(CardSubtype.AURA, CardSubtype.EQUIPMENT)))),
                "{T}: Add {W}{W}. Spend this mana only to cast Aura and/or Equipment spells."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AttachSourceEquipmentToTargetCreatureEffect(Subjects.target(0), Subjects.target(1))),
                "{T}: Attach target Aura or Equipment you control to target creature you control. "
                        + "Activate only as a sorcery.",
                null,
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED,
                List.of(
                        new ControlledPermanentPredicateTargetFilter(
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentHasSubtypePredicate(CardSubtype.AURA),
                                        new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT))),
                                "Target must be an Aura or Equipment you control"),
                        TargetFilters.creatureYouControl()),
                2,
                2
        ).withAllowSharedTargets());
    }
}
