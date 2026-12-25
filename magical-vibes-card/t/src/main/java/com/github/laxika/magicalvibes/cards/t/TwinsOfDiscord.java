package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseManaValueParityAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentsEnterWithAdditionalCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M3C", collectorNumber = "37")
public class TwinsOfDiscord extends Card {

    public TwinsOfDiscord() {
        addTrigger(Triggers.youAttack(), SequenceEffect.of(
                new ChooseManaValueParityAtResolutionEffect(),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new CantBlockEffect(Subjects.narrowed(Subjects.allCreatures(),
                                new PermanentHasChosenParityPredicate(
                                        PermanentHasChosenParityPredicate.Quality.MANA_VALUE))))));

        addStaticEffect(new ConditionalEffect(Conditions.anOpponent(Conditions.wasDealtDamageThisTurn()),
                        new ControlledPermanentsEnterWithAdditionalCountersEffect(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentIsColorlessPredicate(),
                                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()))),
                                2)));
    }
}
