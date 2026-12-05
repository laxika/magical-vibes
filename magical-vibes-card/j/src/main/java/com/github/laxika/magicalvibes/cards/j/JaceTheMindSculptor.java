package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerShufflesZonesIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ExileControllerLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerPutsCardsFromHandOnTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.HandToLibraryPlacement;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "31")
@CardRegistration(set = "VMA", collectorNumber = "74")
@CardRegistration(set = "V13", collectorNumber = "18")
@CardRegistration(set = "A25", collectorNumber = "62")
@CardRegistration(set = "EMA", collectorNumber = "57")
@CardRegistration(set = "2XM", collectorNumber = "56")
@CardRegistration(set = "2XM", collectorNumber = "334")
@CardRegistration(set = "BLC", collectorNumber = "75")
@CardRegistration(set = "BLC", collectorNumber = "93")
public class JaceTheMindSculptor extends Card {

    public JaceTheMindSculptor() {
        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(new DeclareTargetEffect(TargetSpec.harmful(TargetPredicates.player())),
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.targetPlayerDeclaredElsewhere()),
                        new ConditionalEffect(new HappenedThisWay(StepKind.LOOK), new MayEffect(
                                PutCardsIntoLibraryEffect.onBottom(Subjects.cardsThisWay(StepKind.LOOK)),
                                "Put that card on the bottom of that player's library?"))),
                "+2: Look at the top card of target player's library. You may put that card on the bottom of that player's library.",
                anyPlayer()
        ));

        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(new DrawCardEffect(3),
                        TargetPlayerPutsCardsFromHandOnTopOfLibraryEffect.yours(2, HandToLibraryPlacement.TOP)),
                "0: Draw three cards, then put two cards from your hand on top of your library in any order."
        ));

        addActivatedAbility(new ActivatedAbility(
                -1,
                List.of(ReturnToHandEffect.target()),
                "−1: Return target creature to its owner's hand.",
                TargetFilters.creature()
        ));

        addActivatedAbility(new ActivatedAbility(
                -12,
                List.of(new ExileControllerLibraryEffect(Subjects.targetPlayer()),
                        EachPlayerShufflesZonesIntoLibraryEffect.handsOf(Subjects.targetPlayerDeclaredElsewhere())),
                "−12: Exile all cards from target player's library, then that player shuffles their hand into their library.",
                anyPlayer()
        ));
    }

    private static PlayerPredicateTargetFilter anyPlayer() {
        return new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        );
    }
}
