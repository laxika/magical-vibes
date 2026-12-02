package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.ColorManaSymbolsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "THS", collectorNumber = "84")
@CardRegistration(set = "PIO", collectorNumber = "290")
public class DiscipleOfPhenax extends Card {

    public DiscipleOfPhenax() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayerDeclaredElsewhere(), null),
                        new ColorManaSymbolsAmongControlledPermanents(ManaColor.BLACK), "cards to reveal from your hand").by(Subjects.targetPlayerDeclaredElsewhere()),
                RevealCardsFromHandEffect.cards(Subjects.targetPlayer(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                ChooseCardEffect.oneOf(Subjects.revealedThisWay(), "a revealed card for that player to discard"),
                new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
