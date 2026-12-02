package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "31")
@CardRegistration(set = "DDT", collectorNumber = "19")
public class TidalCourier extends Card {

    public TidalCourier() {
        CardPredicate toHand = new CardSubtypePredicate(CardSubtype.MERFOLK);
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(4)),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(toHand)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(toHand)));
        addActivatedAbility(new ActivatedAbility(false, "{3}{U}",
                List.of(new GrantKeywordEffect(Keyword.FLYING, Subjects.source())),
                "{3}{U}: This creature gains flying until end of turn."));
    }
}
