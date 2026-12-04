package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "121")
@CardRegistration(set = "ECL", collectorNumber = "314")
public class TasterOfWares extends Card {

    public TasterOfWares() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayerDeclaredElsewhere(), null),
                                new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.GOBLIN),
                                        CountScope.CONTROLLER), "cards to reveal from your hand")
                        .by(Subjects.targetPlayerDeclaredElsewhere()),
                RevealCardsFromHandEffect.cards(Subjects.targetPlayer(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                ChooseCardEffect.oneOf(Subjects.revealedThisWay(), "a revealed card for that player to exile"),
                ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                AllowPlayCardsFromExileEffect.whileYouControlSource(Subjects.cardsThisWay(StepKind.EXILE,
                                new CardAnyOfPredicate(List.of(
                                        new CardTypePredicate(CardType.INSTANT),
                                        new CardTypePredicate(CardType.SORCERY)))))
                        .withAnyManaType().mayOnlyCast());
    }
}
