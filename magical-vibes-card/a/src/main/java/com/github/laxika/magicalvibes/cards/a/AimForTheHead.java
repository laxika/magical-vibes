package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "VOW", collectorNumber = "92")
@CardRegistration(set = "DBL", collectorNumber = "359")
public class AimForTheHead extends Card {

    public AimForTheHead() {
        var zombiePredicate = new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE);
        var zombieFilter = new PermanentPredicateTargetFilter(
                zombiePredicate,
                "Target must be a Zombie.");
        var opponentFilter = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent.");

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Exile target Zombie",
                        new ExileTargetPermanentEffect(zombiePredicate),
                        zombieFilter),
                new ChooseOneEffect.ChooseOneOption(
                        "Target opponent exiles two cards from their hand",
                        SequenceEffect.of(ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayer(), null), 2, "cards to exile from your hand")
                        .by(Subjects.targetPlayerDeclaredElsewhere()),
                                ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE))),
                        opponentFilter)
        )));
    }
}
