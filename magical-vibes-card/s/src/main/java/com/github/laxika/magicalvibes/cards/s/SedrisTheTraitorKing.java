package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.GrantGraveyardAbilityToCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ALA", collectorNumber = "193")
@CardRegistration(set = "2X2", collectorNumber = "274")
public class SedrisTheTraitorKing extends Card {

    public SedrisTheTraitorKing() {
        // Each creature card in your graveyard has unearth {2}{B}.
        // (Unearth {2}{B}: Return the card to the battlefield. It gains haste. Exile it at the
        // beginning of the next end step or if it would leave the battlefield. Unearth only as a sorcery.)
        addStaticEffect(new GrantGraveyardAbilityToCardsEffect(new CardTypePredicate(CardType.CREATURE),
                Card.unearthAbility("{2}{B}")));
    }
}
