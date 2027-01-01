package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;

@CardRegistration(set = "BLB", collectorNumber = "86")
public class CoilingRebirth extends Card {

    public CoilingRebirth() {
        CardTypePredicate creatureCards = new CardTypePredicate(CardType.CREATURE);

        addStaticEffect(new GiftEffect());
        addSpellEffect(new ConditionalEffect(new GiftPromised(), new DrawCardEffect(1, Subjects.giftOpponent())));
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(creatureCards));
        addSpellEffect(new ConditionalEffect(new GiftPromised(),
                        CreateTokenCopyOfTargetPermanentEffect.of(Subjects.except(Subjects.returned(), Subjects.controlledBy(Subjects.eachPlayer(),
                                        new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))))
                                .except(CopyExceptions.withBasePowerToughness(1, 1))));
    }
}
