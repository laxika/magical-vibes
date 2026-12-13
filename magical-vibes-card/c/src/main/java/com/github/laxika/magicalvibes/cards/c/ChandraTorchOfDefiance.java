package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "110")
@CardRegistration(set = "KLR", collectorNumber = "117")
@CardRegistration(set = "SS3", collectorNumber = "1")
@CardRegistration(set = "Q06", collectorNumber = "6")
@CardRegistration(set = "FRA", collectorNumber = "244")
public class ChandraTorchOfDefiance extends Card {

    public ChandraTorchOfDefiance() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(ExileTopCardOfOwnLibraryEffect.of(Subjects.you()),
                        CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                                .ifNotCast(DealDamageEffect.to(Subjects.eachOpponent(), 2))),
                "+1: Exile the top card of your library. You may cast that card. If you don't, Chandra deals 2 damage to each opponent."
        ));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new AwardManaEffect(ManaColor.RED, 2)),
                "+1: Add {R}{R}."
        ));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(DealDamageEffect.toTargetCreature(4)),
                "−3: Chandra deals 4 damage to target creature."
        ));

        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.youCastSpell(), DealDamageEffect.toAnyTarget(5)),
                        "Whenever you cast a spell, this emblem deals 5 damage to any target."
                )),
                "−7: You get an emblem with \"Whenever you cast a spell, this emblem deals 5 damage to any target.\""
        ));
    }
}
