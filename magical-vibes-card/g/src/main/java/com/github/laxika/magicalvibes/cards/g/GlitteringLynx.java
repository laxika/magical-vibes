package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SuppressStaticEffectUntilEndOfTurnEffect;

import java.util.List;

@CardRegistration(set = "PCY", collectorNumber = "11")
public class GlitteringLynx extends Card {

    public GlitteringLynx() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(new SuppressStaticEffectUntilEndOfTurnEffect(PreventDamageToRecipientsEffect.class)),
                "{2}: Until end of turn, this creature loses \"Prevent all damage that would be dealt to this creature.\" Any player may activate this ability."
        ).withActivatableByAnyPlayer());
    }
}
