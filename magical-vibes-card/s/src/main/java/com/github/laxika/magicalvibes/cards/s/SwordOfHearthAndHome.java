package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "MH2", collectorNumber = "238")
@CardRegistration(set = "LTC", collectorNumber = "354")
@CardRegistration(set = "LTC", collectorNumber = "384")
public class SwordOfHearthAndHome extends Card {

    public SwordOfHearthAndHome() {
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));
        addStaticEffect(new ProtectionFromColorsEffect(
                Set.of(CardColor.GREEN, CardColor.WHITE), Subjects.attachedCreature()));

        target(new OwnedPermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(), "Target must be a creature you own"), 0, 1)
                .addTrigger(Triggers.equippedCreatureDealsCombatDamageToPlayer(),
                        new ExileTargetPermanentEffect(),
                        new SearchLibraryEffect(CardPredicateUtils.basicLand(),
                                LibrarySearchDestination.KEEP_IN_LIBRARY, null, false),
                        new PutCardsOntoBattlefieldEffect(Subjects.allOf(
                                Subjects.cardsThisWay(StepKind.EXILE), Subjects.foundThisWay()))
                                .underControlOf(Subjects.you()),
                        new ShuffleLibraryEffect(false));

        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
