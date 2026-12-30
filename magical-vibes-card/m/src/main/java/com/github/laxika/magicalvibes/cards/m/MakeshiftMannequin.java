package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LRW", collectorNumber = "124")
@CardRegistration(set = "ARC", collectorNumber = "20")
public class MakeshiftMannequin extends Card {

    public MakeshiftMannequin() {
        // Return target creature card from your graveyard to the battlefield with a mannequin
        // counter on it. For as long as that creature has a mannequin counter on it, it has
        // "When this creature becomes the target of a spell or ability, sacrifice it."
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)).withCounters(CounterType.MANNEQUIN, 1));
        addSpellEffect(GrantStaticEffectToPermanentsEffect.whileCounterRemains(
                new GrantTriggeredAbilityEffect(new TriggeredAbility(
                        Triggers.becomesTargetOfSpellOrAbility(), new SacrificeSelfEffect()), Subjects.target()),
                Subjects.returned(), CounterType.MANNEQUIN));
    }
}
