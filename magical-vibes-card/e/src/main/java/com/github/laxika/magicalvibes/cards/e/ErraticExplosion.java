package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ONS", collectorNumber = "201")
@CardRegistration(set = "PC2", collectorNumber = "41")
@CardRegistration(set = "PCA", collectorNumber = "41")
public class ErraticExplosion extends Card {

    public ErraticExplosion() {
        addSpellEffect(new RevealCardsFromTopUntilEffect(new CardNotPredicate(new CardTypePredicate(CardType.LAND))));
        addSpellEffect(DealDamageEffect.toAnyTarget(AmountThisWay.revealedManaValue()));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottom(Subjects.revealedThisWay()));
    }
}
