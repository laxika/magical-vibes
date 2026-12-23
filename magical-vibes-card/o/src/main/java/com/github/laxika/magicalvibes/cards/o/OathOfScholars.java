package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMoreCardsInHandThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EXO", collectorNumber = "42")
public class OathOfScholars extends Card {

    public OathOfScholars() {
        target(new PlayerPredicateTargetFilter(
                new PlayerHasMoreCardsInHandThanControllerPredicate(1, true),
                "Target player must be an opponent with more cards in hand than the current player"
        )).addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                DeclareTargetEffect.of(TargetPredicates.player()),
                new MayEffect(
                        SequenceEffect.oneAction(
                                new DiscardHandEffect(Subjects.activePlayer()),
                                new DrawCardEffect(3, Subjects.activePlayer())),
                        "Discard your hand and draw three cards?",
                        null,
                        MayChoicePlayer.ACTIVE_PLAYER));
    }
}
