package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageFromCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.GoadEquippedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "97")
@CardRegistration(set = "WHO", collectorNumber = "391")
@CardRegistration(set = "WHO", collectorNumber = "702")
@CardRegistration(set = "WHO", collectorNumber = "982")
public class TheSoundOfDrums extends Card {

    public TheSoundOfDrums() {
        target(TargetFilters.creature())
                .addStaticEffect(new GoadEquippedCreatureEffect())
                .addStaticEffect(new DoubleDamageFromCreaturesEffect(Subjects.attachedCreature())
                        .onlyDoubling(DoubleDamageFromCreaturesEffect.DamageScope.COMBAT));

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{R}",
                List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "{2}{R}: Return this card from your graveyard to your hand."
        ));
    }
}
