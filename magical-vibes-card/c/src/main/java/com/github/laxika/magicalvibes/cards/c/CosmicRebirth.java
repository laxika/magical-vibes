package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;

@CardRegistration(set = "MAT", collectorNumber = "28")
@CardRegistration(set = "MAT", collectorNumber = "78")
@CardRegistration(set = "MAT", collectorNumber = "128")
@CardRegistration(set = "MAT", collectorNumber = "208")
public class CosmicRebirth extends Card {

    public CosmicRebirth() {
        PutCardsOntoBattlefieldEffect toBattlefield = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardIsPermanentPredicate());
        PutCardsIntoHandEffect toHand = PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardIsPermanentPredicate());

        addSpellEffect(new ConditionalEffect(
                new TargetGraveyardCardMatches(new CardMaxManaValuePredicate(3), "a card with mana value 3 or less"),
                new MayEffect(toBattlefield, "Put it onto the battlefield?", toHand)));
        addSpellEffect(new ConditionalEffect(
                new TargetGraveyardCardMatches(new CardMinManaValuePredicate(4), "a card with mana value 4 or more"), toHand));
        addSpellEffect(new GainLifeEffect(3));
    }
}
