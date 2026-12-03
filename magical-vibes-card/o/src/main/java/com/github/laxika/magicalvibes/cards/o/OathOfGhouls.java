package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasFewerCreatureCardsInGraveyardThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EXO", collectorNumber = "69")
public class OathOfGhouls extends Card {

    public OathOfGhouls() {
        target(new PlayerPredicateTargetFilter(
                new PlayerHasFewerCreatureCardsInGraveyardThanControllerPredicate(1, true),
                "Target player must be an opponent with fewer creature cards in their graveyard than the current player"
        )).addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                DeclareTargetEffect.of(TargetPredicates.player()),
                new MayEffect(
                        SequenceEffect.of(
                                ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.activePlayer(),
                                                new CardTypePredicate(CardType.CREATURE)),
                                        "a creature card to return to your hand").by(Subjects.activePlayer()),
                                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE))),
                        "Return a creature card from your graveyard to your hand?",
                        null,
                        MayChoicePlayer.ACTIVE_PLAYER));
    }
}
