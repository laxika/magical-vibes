package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HBG", collectorNumber = "49")
public class ChaosBalor extends Card {

    public ChaosBalor() {
        setMultiTargetConstraint(MultiTargetConstraint.DISTINCT_TARGETS);
        var playerTarget = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player.");
        var nonlandCard = new CardNotPredicate(new CardTypePredicate(CardType.LAND));
        ChooseOneEffect modes = new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target player discards all the cards in their hand, then seeks that many nonland cards.",
                        List.of(new DiscardHandEffect(Subjects.targetPlayer()),
                                new SeekLibraryEffect(new AmountThisWay(StepKind.DISCARD), nonlandCard,
                                        LibrarySearchDestination.HAND).by(Subjects.targetPlayerDeclaredElsewhere())),
                        playerTarget),
                new ChooseOneEffect.ChooseOneOption(
                        "Chaos Balor deals 2 damage to target player and they create two Treasure tokens.",
                        List.of(
                                DealDamageEffect.toTargetPlayerOrPlaneswalker(2),
                                CreateTokenEffect.ofTreasureToken(2).forController(Subjects.targetPlayer())),
                        playerTarget),
                new ChooseOneEffect.ChooseOneOption(
                        "Chaos Balor deals 2 damage to each creature target player controls. Those creatures perpetually get +2/+0.",
                        List.of(
                                DealDamageEffect.toEachCreatureOfTargetedPlayer(2),
                                new PerpetuallyBoostTargetCreatureEffect(Subjects.controlledBy(
                                        Subjects.targetPlayerDeclaredElsewhere(), new PermanentIsCreaturePredicate()),
                                        2, 0)),
                        playerTarget)
        ), 2);

        addTrigger(Triggers.attacks(), new ChooseOneAtTriggerTimeEffect(modes));
        addTrigger(Triggers.dies(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(modes));
    }
}
