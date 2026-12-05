package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TMP", collectorNumber = "79")
public class Precognition extends Card {

    public Precognition() {
        // At the beginning of your upkeep, you may look at the top card of target opponent's
        // library. If you do, you may put that card on the bottom of that player's library.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new MayEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.targetPlayer()),
                        "Look at the top card of target opponent's library?"),
                new ConditionalEffect(new HappenedThisWay(StepKind.LOOK), new MayEffect(
                        PutCardsIntoLibraryEffect.onBottom(Subjects.cardsThisWay(StepKind.LOOK)),
                        "Put that card on the bottom of that player's library?")));
    }
}
