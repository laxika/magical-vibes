package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ONS", collectorNumber = "214")
public class Kaboom extends Card {

    public Kaboom() {
        // "For each of them": the whole process for one target after another, in turn order (2022-09-09 ruling).
        target(0, 99).addSpellEffect(RepeatEffect.forEachTarget(SequenceEffect.of(
                new RevealCardsFromTopUntilEffect(new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                DealDamageEffect.toTargetPlayerOrPlaneswalker(AmountThisWay.revealedManaValue()),
                PutCardsIntoLibraryEffect.onBottom(Subjects.revealedThisWay()))));
    }
}
