package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BLC", collectorNumber = "35")
@CardRegistration(set = "BLC", collectorNumber = "68")
public class TrailtrackerScout extends Card {

    public TrailtrackerScout() {
        addActivatedAbility(ManaAbilities.tapForAnyColor());
        addTrigger(Triggers.youCastSpell().expend(8),
                new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        new CardIsPermanentPredicate(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)));
    }
}
