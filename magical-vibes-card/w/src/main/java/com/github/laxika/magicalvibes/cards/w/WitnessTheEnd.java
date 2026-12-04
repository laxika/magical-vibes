package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "OGW", collectorNumber = "82")
public class WitnessTheEnd extends Card {

    public WitnessTheEnd() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.targetPlayer(), null), 2, "cards to exile from your hand")
                        .by(Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)))
                .addSpellEffect(new LoseLifeEffect(2, Subjects.targetPlayer()));
    }
}
