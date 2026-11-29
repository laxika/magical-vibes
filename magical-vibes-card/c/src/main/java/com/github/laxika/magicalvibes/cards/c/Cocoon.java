package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapWithCounterEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CHR", collectorNumber = "59")
@CardRegistration(set = "LEG", collectorNumber = "178")
public class Cocoon extends Card {

    public Cocoon() {
        var tapPermanents = new TapPermanentsEffect(Subjects.target());
        target(TargetFilters.creatureYouControl())
                .bindEffect(tapPermanents);

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                tapPermanents,
                PutCountersEffect.onSelf(CounterType.PUPA, 3));
        addStaticEffect(DoesntUntapWithCounterEffect.enchanted(CounterType.PUPA));
        // "Enchanted creature" after the Aura is sacrificed is the creature it last enchanted (CR 608.2h).
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                RemoveCountersEffect.fromSelf(CounterType.PUPA, 1),
                new ConditionalEffect(new NotCondition(HappenedThisWay.removedCounters()), SequenceEffect.of(
                        new SacrificeSelfEffect(),
                        new PutCountersEffect(Subjects.attachedCreature(), CounterType.PLUS_ONE_PLUS_ONE, 1),
                        new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature(), Duration.PERMANENT))));
    }
}
