package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OPC2", collectorNumber = "38")
@CardRegistration(set = "OPCA", collectorNumber = "81")
@CardRegistration(set = "MOC", collectorNumber = "161")
public class TrugaJungle extends Card {

    public TrugaJungle() {
        addStaticEffect(new GrantActivatedAbilityEffect(
                ManaAbilities.tapForAnyColor(), Subjects.otherLands()));
        CardPredicate toHand = new CardTypePredicate(CardType.LAND);
        addTrigger(Triggers.chaosEnsues(),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(3)),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(toHand)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(toHand)));
    }
}
