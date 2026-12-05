package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "TMP", collectorNumber = "301")
public class PhyrexianGrimoire extends Card {

    public PhyrexianGrimoire() {
        CardSubject topTwo = Subjects.topCardsOfGraveyard(Subjects.you(), 2);
        CardSubject chosen = Subjects.cardsThisWay(StepKind.CHOOSE);
        // The other card goes to the hand before the chosen one leaves, so "the other one" is still read among the
        // same top two cards.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(
                        ChooseCardEffect.oneOf(topTwo, "one of the top two cards of their graveyard to exile")
                                .by(Subjects.targetPlayerDeclaredElsewhere()),
                        new PutCardsIntoHandEffect(Subjects.except(topTwo, chosen)),
                        ExileCardsEffect.cards(chosen)),
                "{4}, {T}: Target opponent chooses one of the top two cards of your graveyard. "
                        + "Exile that card and put the other one into your hand.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "You must target an opponent.")));
    }
}
