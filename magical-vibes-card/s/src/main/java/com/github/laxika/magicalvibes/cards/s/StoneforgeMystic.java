package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "20")
@CardRegistration(set = "SLD", collectorNumber = "1253")
@CardRegistration(set = "2XM", collectorNumber = "31")
@CardRegistration(set = "2XM", collectorNumber = "337")
@CardRegistration(set = "SPG", collectorNumber = "29")
public class StoneforgeMystic extends Card {

    public StoneforgeMystic() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new MayEffect(new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.EQUIPMENT)),
                        "Search your library for an Equipment card?"));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{W}",
                List.of(new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardSubtypePredicate(CardSubtype.EQUIPMENT), "an Equipment card"),
                        "Put an Equipment card from your hand onto the battlefield?"
                )),
                "{1}{W}, {T}: You may put an Equipment card from your hand onto the battlefield."
        ));
    }
}
