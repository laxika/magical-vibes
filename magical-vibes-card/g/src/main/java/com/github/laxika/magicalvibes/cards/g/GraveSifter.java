package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C14", collectorNumber = "44")
@CardRegistration(set = "CMA", collectorNumber = "112")
public class GraveSifter extends Card {

    public GraveSifter() {
        // Each player chooses their type and then their cards before the next player chooses; all return at once.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                RepeatEffect.forEachPlayer(Subjects.eachPlayer(), SequenceEffect.of(
                        ChooseCreatureTypeAtResolutionEffect.each(Subjects.triggeringPlayer()),
                        ChooseCardEffect.upTo(Subjects.cardsInGraveyards(Subjects.triggeringPlayer(),
                                        new CardHasTypeChosenThisResolutionPredicate()), Integer.MAX_VALUE,
                                        "cards of the chosen type")
                                .by(Subjects.triggeringPlayer()))),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
