package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantChosenKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "108")
public class HuntersAxe extends Card {

    public HuntersAxe() {
        // Equipped creature gets +2/+0 and has "Whenever this creature attacks,
        // it gains your choice of trample or deathtouch until end of turn."
        addStaticEffect(new StaticBoostEffect(2, 0, Subjects.attachedCreature()));
        addStaticEffect(new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.attacks(),
                        new GrantChosenKeywordEffect(List.of(Keyword.TRAMPLE, Keyword.DEATHTOUCH), Subjects.source())),
                Subjects.attachedCreature()));
        // Equip {2}
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
