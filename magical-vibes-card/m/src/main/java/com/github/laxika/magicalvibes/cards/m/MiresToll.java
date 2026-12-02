package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "WWK", collectorNumber = "60")
@CardRegistration(set = "DDR", collectorNumber = "55")
public class MiresToll extends Card {

    public MiresToll() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(SequenceEffect.of(
                    ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayerDeclaredElsewhere(), null),
                            new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.SWAMP), CountScope.CONTROLLER), "cards to reveal from your hand").by(Subjects.targetPlayerDeclaredElsewhere()),
                    RevealCardsFromHandEffect.cards(Subjects.targetPlayer(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                    ChooseCardEffect.oneOf(Subjects.revealedThisWay(), "a revealed card for that player to discard"),
                    new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
