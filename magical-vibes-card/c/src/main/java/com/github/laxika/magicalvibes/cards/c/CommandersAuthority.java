package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AVR", collectorNumber = "13")
public class CommandersAuthority extends Card {

    public CommandersAuthority() {
        target(TargetFilters.creature()).addStaticEffect(new GrantTriggeredAbilityEffect(new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU),
                CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE,
                        CardSubtype.HUMAN)), Subjects.attachedCreature()));
    }
}
