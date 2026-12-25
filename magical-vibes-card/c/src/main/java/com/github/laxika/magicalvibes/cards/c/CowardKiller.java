package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject.OtherPermanentsSharing.SharedQuality;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TimeTravelEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

/** Coward // Killer, a split spell with one mode for each half. */
@CardRegistration(set = "WHO", collectorNumber = "77")
@CardRegistration(set = "WHO", collectorNumber = "682")
public class CowardKiller extends Card {

    public CowardKiller() {
        TargetFilter creature = TargetFilters.creature();
        CardEffect coward = SequenceEffect.of(
                ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()),
                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.adds(CardSubtype.COWARD),
                        Subjects.target()),
                new TimeTravelEffect(1));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Coward — Target creature can't block this turn and becomes a Coward in addition to its other types until end of turn. Time travel.",
                        coward,
                        creature
                ).withManaCost("{1}{R}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Killer — Deals 3 damage to target creature and each other creature that shares a creature type with it",
                        SequenceEffect.simultaneous(DealDamageEffect.toTargetCreature(3),
                                DealDamageEffect.toEach(
                                        Subjects.otherCreaturesSharing(Subjects.target(), SharedQuality.CREATURE_TYPE),
                                        3)),
                        creature
                ).withManaCost("{2}{R}{R}")
        )));
    }
}
