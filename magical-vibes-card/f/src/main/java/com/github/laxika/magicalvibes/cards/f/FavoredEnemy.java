package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.NoteMostPrevalentCreatureTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HBG", collectorNumber = "66")
public class FavoredEnemy extends Card {

    public FavoredEnemy() {
        // "An opponent's library": the opponent is chosen as it enters (the one opponent, unasked).
        addStaticEffect(ChoosePlayerOnEnterEffect.opponent());
        addStaticEffect(new NoteMostPrevalentCreatureTypeOnEnterEffect());

        target(TargetFilters.creatureYouControl());
        target(TargetFilters.creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new FightTargetsEffect());

        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.creatureDies(
                                new PermanentHasSourceChosenSubtypePredicate(),
                                ObjectRelation.OPPONENT_CONTROLS),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE));
    }
}
