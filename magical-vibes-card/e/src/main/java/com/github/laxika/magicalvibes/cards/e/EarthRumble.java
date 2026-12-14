package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EarthbendTargetLandEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "TLA", collectorNumber = "174")
public class EarthRumble extends Card {

    public EarthRumble() {
        target(TargetFilters.landYouControl()).addSpellEffect(new EarthbendTargetLandEffect(2));

        // The spell's one target is the land, so it resolves only when the land is still a legal target and the
        // earthbend happens: "when you do" always triggers. Its two targets are the reflexive ability's own, chosen as
        // it goes on the stack (CR 603.12, 603.3d).
        FightTargetsEffect fight = new FightTargetsEffect(1, 2);
        addSpellEffect(new QueueReflexiveAbilityEffect(fight));
        target(TargetFilters.creatureYouControl(), 0, 1).bindEffect(fight);
        target(TargetFilters.creatureAnOpponentControls()).bindEffect(fight);
    }
}
