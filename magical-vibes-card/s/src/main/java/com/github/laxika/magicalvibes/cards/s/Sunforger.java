package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardWithoutPayingManaCostIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnattachSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "272")
@CardRegistration(set = "MM2", collectorNumber = "232")
@CardRegistration(set = "2XM", collectorNumber = "293")
@CardRegistration(set = "SLD", collectorNumber = "2381")
@CardRegistration(set = "C16", collectorNumber = "275")
public class Sunforger extends Card {

    public Sunforger() {
        addStaticEffect(new StaticBoostEffect(4, 0, Subjects.attachedCreature()));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}{W}",
                List.of(
                        new UnattachSourceEquipmentCost(),
                        new SearchLibraryEffect(
                                new CardAllOfPredicate(List.of(
                                        new CardAnyOfPredicate(List.of(
                                                new CardColorPredicate(CardColor.RED),
                                                new CardColorPredicate(CardColor.WHITE))),
                                        new CardTypePredicate(CardType.INSTANT))),
                                LibrarySearchDestination.KEEP_IN_LIBRARY,
                                new ManaValueBound(new Fixed(4), false, 0), false),
                        new CastCardWithoutPayingManaCostIfAbleEffect(Subjects.foundThisWay()),
                        new ShuffleLibraryEffect(false)
                ),
                "{R}{W}, Unattach this Equipment: Search your library for a red or white instant card "
                        + "with mana value 4 or less and cast that card without paying its mana cost. "
                        + "Then shuffle."
        ));
        addActivatedAbility(new EquipActivatedAbility("{3}"));
    }
}
