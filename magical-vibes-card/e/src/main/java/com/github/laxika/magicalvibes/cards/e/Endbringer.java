package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "OGW", collectorNumber = "3")
@CardRegistration(set = "M3C", collectorNumber = "156")
public class Endbringer extends Card {

    public Endbringer() {
        addStaticEffect(new UntapAllPermanentsYouControlDuringEachOtherPlayersStepEffect(
                TurnStep.UNTAP,
                Subjects.source()));

        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(DealDamageEffect.toAnyTarget(1)),
                "{T}: Endbringer deals 1 damage to any target."));

        addActivatedAbility(new ActivatedAbility(true, "{C}",
                List.of(
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CantAttackEffect(), Subjects.target()),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                "{C}, {T}: Target creature can't attack or block this turn.",
                TargetFilters.creature()));

        addActivatedAbility(new ActivatedAbility(true, "{C}{C}",
                List.of(new DrawCardEffect()), "{C}{C}, {T}: Draw a card."));
    }
}
