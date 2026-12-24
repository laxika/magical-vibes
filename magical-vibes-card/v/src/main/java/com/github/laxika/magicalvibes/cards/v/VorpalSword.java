package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "124")
public class VorpalSword extends Card {

    public VorpalSword() {
        addStaticEffect(new StaticBoostEffect(2, 0, Subjects.attachedCreature()));
        addStaticEffect(new GrantKeywordEffect(Keyword.DEATHTOUCH, Subjects.attachedCreature()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}{B}{B}{B}",
                List.of(GrantEffectToTargetEffect.untilEndOfTurn(
                        new TriggeredAbility(Triggers.equippedCreatureDealsCombatDamageToPlayer(),
                        new ControllerLosesGameEffect(Subjects.triggeringPlayer())), Subjects.source())),
                "Until end of turn, this Equipment gains \"Whenever equipped creature deals combat damage to a player, that player loses the game.\""));

        addActivatedAbility(new EquipActivatedAbility("{B}{B}"));
    }
}
