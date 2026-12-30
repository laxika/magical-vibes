package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MadnessCast;
import com.github.laxika.magicalvibes.model.condition.CastForMadnessCost;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FUT", collectorNumber = "86")
@CardRegistration(set = "UMA", collectorNumber = "100")
@CardRegistration(set = "TSR", collectorNumber = "118")
@CardRegistration(set = "C19", collectorNumber = "117")
public class GraveScrabbler extends Card {

    public GraveScrabbler() {
        addCastingOption(new MadnessCast("{1}{B}"));

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new CastForMadnessCost()),
                new MayEffect(
                        new PutCardsIntoHandEffect(Subjects.targetCard(
                                new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.ALL_GRAVEYARDS)),
                        "Return target creature card from a graveyard to its owner's hand?"));
    }
}
