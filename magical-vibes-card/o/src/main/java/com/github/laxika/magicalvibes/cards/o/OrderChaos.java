package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "132")
@CardRegistration(set = "HOP", collectorNumber = "104")
@CardRegistration(set = "DMR", collectorNumber = "212")
@CardRegistration(set = "C16", collectorNumber = "240")
public class OrderChaos extends Card {

    public OrderChaos() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Order — Exile target attacking creature",
                        new ExileTargetPermanentEffect(),
                        TargetFilters.attackingCreature()
                ).withManaCost("{3}{W}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Chaos — Creatures can't block this turn",
                        GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                                new CantBlockEffect(Subjects.controlledBy(Subjects.eachPlayer())))
                ).withManaCost("{2}{R}")
        )));
    }
}
