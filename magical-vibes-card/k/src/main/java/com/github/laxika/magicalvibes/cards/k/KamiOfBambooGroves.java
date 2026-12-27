package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ConjureCardNamedIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YNEO", collectorNumber = "24")
public class KamiOfBambooGroves extends Card {

    public KamiOfBambooGroves() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHandTapped(new CardTypePredicate(CardType.LAND), "a land card"),
                "Put a land card from your hand onto the battlefield tapped?"));

        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{2}{G}",
                List.of(SequenceEffect.of(
                        new ConjureCardNamedIntoHandEffect("LEA", "294", false),
                        new ConjureCardNamedIntoHandEffect("LEA", "294", false))),
                "Channel — {2}{G}, Discard this card: Conjure two cards named Forest into your hand."
        ));
    }
}
