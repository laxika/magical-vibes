package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ARB", collectorNumber = "62")
@CardRegistration(set = "MM2", collectorNumber = "188")
@CardRegistration(set = "UMA", collectorNumber = "209")
@CardRegistration(set = "CMD", collectorNumber = "233")
public class VengefulRebirth extends Card {

    public VengefulRebirth() {
        // Return target card from your graveyard to your hand.
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(null));

        // If you return a nonland card to your hand this way, Vengeful Rebirth deals damage equal to that card's mana
        // value to any target.
        addSpellEffect(new ConditionalEffect(
                HappenedThisWay.toACard(StepKind.RETURN, new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                DealDamageEffect.toAnyTarget(AmountThisWay.returnedManaValue())));

        // Exile Vengeful Rebirth.
        addSpellEffect(new ExileSpellEffect());
    }
}
