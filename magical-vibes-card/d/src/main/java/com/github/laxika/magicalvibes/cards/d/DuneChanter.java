package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeToOwnLandsAndLandCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "OTC", collectorNumber = "31")
@CardRegistration(set = "OTC", collectorNumber = "67")
public class DuneChanter extends Card {

    public DuneChanter() {
        addStaticEffect(new GrantSubtypeToOwnLandsAndLandCardsEffect(CardSubtype.DESERT));
        addStaticEffect(new GrantActivatedAbilityEffect(
                ManaAbilities.tapForAnyColor(), Subjects.landsYouControl()));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new MillEffect(2, Subjects.you()),
                        new GainLifeEffect(AmountThisWay.milledCards(new CardTypePredicate(CardType.LAND)))),
                "{T}: Mill two cards. You gain 1 life for each land card milled this way."));
    }
}
