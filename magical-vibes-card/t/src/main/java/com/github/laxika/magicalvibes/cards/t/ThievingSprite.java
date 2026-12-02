package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "LRW", collectorNumber = "143")
@CardRegistration(set = "MMA", collectorNumber = "101")
public class ThievingSprite extends Card {

    public ThievingSprite() {
        // Flying — auto-loaded from Scryfall.
        //
        // When this creature enters, target player reveals X cards from their hand, where X is the
        // number of Faeries you control (Thieving Sprite counts itself). You choose one of those
        // cards; that player discards it.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayerDeclaredElsewhere(), null),
                        new PermanentCount(new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.FAERIE)),
                                CountScope.CONTROLLER), "cards to reveal from your hand").by(Subjects.targetPlayerDeclaredElsewhere()),
                RevealCardsFromHandEffect.cards(Subjects.targetPlayer(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                ChooseCardEffect.oneOf(Subjects.revealedThisWay(), "a revealed card for that player to discard"),
                new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
