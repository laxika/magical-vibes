package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EachOpponentExilesFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "HOU", collectorNumber = "140")
@CardRegistration(set = "AKR", collectorNumber = "247")
@CardRegistration(set = "SLC", collectorNumber = "2017")
@CardRegistration(set = "2X2", collectorNumber = "260")
public class NicolBolasGodPharaoh extends Card {

    public NicolBolasGodPharaoh() {
        // +2: Target opponent exiles cards from the top of their library until they exile a
        // nonland card. Until end of turn, you may cast that card without paying its mana cost.
        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(ExileCardsFromTopUntilEffect.untilNonland(Subjects.targetPlayer()),
                        AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE,
                                ExileCardsFromTopUntilEffect.NONLAND)).mayOnlyCast().withoutPayingManaCost()),
                "+2: Target opponent exiles cards from the top of their library until they exile a "
                        + "nonland card. Until end of turn, you may cast that card without paying its mana cost.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Must target an opponent"
                )
        ));

        // +1: Each opponent exiles two cards from their hand.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new EachOpponentExilesFromHandEffect(2)),
                "+1: Each opponent exiles two cards from their hand."
        ));

        // −4: deals 7 damage to target opponent, creature an opponent controls, or planeswalker
        // an opponent controls. ANY_TARGET + filters restrict to opponents / their permanents.
        addActivatedAbility(new ActivatedAbility(
                -4,
                List.of(DealDamageEffect.toAnyTarget(7)),
                "−4: Nicol Bolas, God-Pharaoh deals 7 damage to target opponent, creature an "
                        + "opponent controls, or planeswalker an opponent controls.",
                new AnyTargetPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()),
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentIsPlaneswalkerPredicate())))),
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent or a permanent an opponent controls"
                )
        ));

        // −12: Exile each nonland permanent your opponents control.
        addActivatedAbility(new ActivatedAbility(
                -12,
                List.of(ExileTargetPermanentEffect.all(new PermanentAllOfPredicate(List.of(
                        new PermanentNotPredicate(new PermanentIsLandPredicate()),
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
                )))),
                "−12: Exile each nonland permanent your opponents control."
        ));
    }
}
