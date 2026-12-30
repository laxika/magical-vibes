package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.ControllerExperienceCounters;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExperienceCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "52")
@CardRegistration(set = "CMM", collectorNumber = "346")
@CardRegistration(set = "CMM", collectorNumber = "584")
@CardRegistration(set = "CMM", collectorNumber = "685")
@CardRegistration(set = "CMA", collectorNumber = "186")
@CardRegistration(set = "C15", collectorNumber = "49")
@CardRegistration(set = "TDC", collectorNumber = "297")
public class MerenOfClanNelToth extends Card {

    public MerenOfClanNelToth() {
        addTrigger(Triggers.creatureDies(ObjectRelation.ANOTHER_YOU_CONTROL), new ExperienceCountersEffect(1));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new ConditionalReplacementEffect(
                        new TargetGraveyardCardMatches(CardStatAmountPredicate.manaValueAtMost(new ControllerExperienceCounters()),
                                "a card with mana value up to that amount"),
                        PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))));
    }
}
