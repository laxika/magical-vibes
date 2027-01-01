package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ISD", collectorNumber = "189")
@CardRegistration(set = "C15", collectorNumber = "187")
@CardRegistration(set = "MIC", collectorNumber = "142")
@CardRegistration(set = "CMA", collectorNumber = "122")
public class KessigCagebreakers extends Card {

    public KessigCagebreakers() {
        // Whenever Kessig Cagebreakers attacks, create a 2/2 green Wolf creature token
        // that's tapped and attacking for each creature card in your graveyard.
        addTrigger(Triggers.attacks(), CreateTokenEffect.creature("Wolf", 2, 2, CardColor.GREEN, CardSubtype.WOLF)
                .withAmount(new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER))
                .tappedAndAttacking());
    }
}
