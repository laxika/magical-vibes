package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerSpellsCantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "191")
@CardRegistration(set = "SLD", collectorNumber = "521")
@CardRegistration(set = "BLC", collectorNumber = "98")
public class DomriAnarchOfBolas extends Card {

    public DomriAnarchOfBolas() {
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.creaturesYouControl()));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(
                        new AwardManaOfColorsEffect(List.of(ManaColor.RED, ManaColor.GREEN)),
                        GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                                new ControllerSpellsCantBeCounteredEffect(new CardTypePredicate(CardType.CREATURE),
                                        true))),
                "+1: Add {R} or {G}. Creature spells you cast this turn can't be countered."
        ));

        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(new FightTargetsEffect()),
                "−2: Target creature you control fights target creature you don't control.",
                null, -2, null, null,
                List.of(TargetFilters.creatureYouControl(), TargetFilters.creatureAnOpponentControls()),
                2, 2
        ));
    }
}
