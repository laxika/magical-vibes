package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BRO", collectorNumber = "95")
@CardRegistration(set = "FCA", collectorNumber = "35")
@CardRegistration(set = "MB2", collectorNumber = "245")
@CardRegistration(set = "TDC", collectorNumber = "181")
public class GixYawgmothPraetor extends Card {

    public GixYawgmothPraetor() {
        addTrigger(Triggers.creatureDealsCombatDamageToOpponent()
                        .withFilter(new PermanentIsCreaturePredicate()),
                UnlessPaysEffect.mayPay(Subjects.controllerOf(Subjects.triggering()), new PayLifeCost(1),
                                new DrawCardEffect(1, Subjects.controllerOf(Subjects.triggering())))
                        .withPrompt("Pay 1 life to draw a card?"));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}{B}{B}{B}",
                List.of(
                        new DiscardXCardsCost(),
                        ExileTopCardOfOwnLibraryEffect.of(Subjects.targetPlayer(), new XValue()),
                        CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))
                                .playingLandsToo()),
                "{4}{B}{B}{B}, Discard X cards: Exile the top X cards of target opponent's library. "
                        + "You may play lands and cast spells from among cards exiled this way without "
                        + "paying their mana costs.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Must target an opponent"))
                .withXValue());
    }
}
