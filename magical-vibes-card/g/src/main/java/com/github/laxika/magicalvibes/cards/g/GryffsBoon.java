package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "INR", collectorNumber = "25")
@CardRegistration(set = "INR", collectorNumber = "342")
@CardRegistration(set = "SOI", collectorNumber = "20")
@CardRegistration(set = "SIR", collectorNumber = "31")
@CardRegistration(set = "AFC", collectorNumber = "67")
public class GryffsBoon extends Card {

    public GryffsBoon() {
        // Enchant creature
        target(TargetFilters.creature());
        // Enchanted creature gets +1/+0 and has flying.
        addStaticEffect(new StaticBoostEffect(1, 0, Set.of(Keyword.FLYING), Subjects.attachedCreature()));

        // {3}{W}: Return this card from your graveyard to the battlefield attached to target
        // creature. Activate only as a sorcery.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{W}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceCard()).underControlOf(Subjects.you())
                        .attachedTo(Subjects.target())),
                "{3}{W}: Return this card from your graveyard to the battlefield attached to target "
                        + "creature. Activate only as a sorcery.",
                TargetFilters.creature(),
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
