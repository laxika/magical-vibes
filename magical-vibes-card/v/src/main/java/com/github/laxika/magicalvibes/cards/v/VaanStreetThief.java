package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardControllerDoesNotOwnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "FIN", collectorNumber = "168")
@CardRegistration(set = "FIN", collectorNumber = "390")
@CardRegistration(set = "FIN", collectorNumber = "467")
@CardRegistration(set = "FIN", collectorNumber = "535")
public class VaanStreetThief extends Card {

    public VaanStreetThief() {
        Set<CardSubtype> thiefSubtypes = Set.of(CardSubtype.SCOUT, CardSubtype.PIRATE, CardSubtype.ROGUE);

        addTrigger(Triggers.creatureYouControlDealsCombatDamageToPlayer()
                        .withFilter(new PermanentHasAnySubtypePredicate(thiefSubtypes)),
                TriggerOptions.ONE_OR_MORE,
                ExileTopCardOfOwnLibraryEffect.of(Subjects.triggeringPlayer()),
                CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                        .ifNotCast(CreateTokenEffect.ofTreasureToken(1)));
        addTrigger(Triggers.youCastSpell().withFilter(new CardControllerDoesNotOwnPredicate()),
                PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentHasAnySubtypePredicate(thiefSubtypes)));
    }
}
