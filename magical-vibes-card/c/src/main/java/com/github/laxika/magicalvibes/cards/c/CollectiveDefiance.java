package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "149")
@CardRegistration(set = "EMN", collectorNumber = "123")
@CardRegistration(set = "SIR", collectorNumber = "148")
@CardRegistration(set = "OTP", collectorNumber = "21")
public class CollectiveDefiance extends Card {

    public CollectiveDefiance() {
        setAllowSharedTargets(true);
        // Escalate {1} (Pay this cost for each mode chosen beyond the first.)
        addCastingCost(EscalateCost.escalate("{1}"));

        var playerFilter = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player.");
        var creatureFilter = new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(),
                "Target must be a creature.");
        var opponentOrPlaneswalkerFilter = new AnyTargetPredicateTargetFilter(
                new PermanentIsPlaneswalkerPredicate(),
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent or planeswalker.");

        // Choose one or more —
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target player discards all the cards in their hand, then draws that many cards",
                        SequenceEffect.of(new DiscardHandEffect(Subjects.targetPlayer()),
                                new DrawCardEffect(new AmountThisWay(StepKind.DISCARD),
                                        Subjects.targetPlayerDeclaredElsewhere())),
                        playerFilter),
                new ChooseOneEffect.ChooseOneOption(
                        "Collective Defiance deals 4 damage to target creature",
                        DealDamageEffect.toTargetCreature(4),
                        creatureFilter),
                new ChooseOneEffect.ChooseOneOption(
                        "Collective Defiance deals 3 damage to target opponent or planeswalker",
                        DealDamageEffect.toTargetOpponentOrPlaneswalker(3),
                        opponentOrPlaneswalkerFilter)
        )));
    }
}
