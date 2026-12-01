package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "FIN", collectorNumber = "183")
@CardRegistration(set = "FIN", collectorNumber = "470")
public class DiamondWeapon extends Card {

    public DiamondWeapon() {
        addStaticEffect(new ReduceOwnCastCostEffect(
                new CardsInGraveyard(new CardIsPermanentPredicate(), CountScope.CONTROLLER)));
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).combatOnly());
    }
}
