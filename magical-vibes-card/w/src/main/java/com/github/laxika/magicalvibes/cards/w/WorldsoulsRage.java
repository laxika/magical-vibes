package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MKM", collectorNumber = "244")
@CardRegistration(set = "MKM", collectorNumber = "316")
@CardRegistration(set = "EOC", collectorNumber = "130")
public class WorldsoulsRage extends Card {

    public WorldsoulsRage() {
        addSpellEffect(DealDamageEffect.toAnyTarget(new XValue()));
        addSpellEffect(PutCardsOntoBattlefieldEffect.upToFromYourHandOrGraveyard(
                new XValue(), new CardTypePredicate(CardType.LAND), "land cards",
                PutCardsOntoBattlefieldEffect::enteringTapped));
    }
}
