package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ISD", collectorNumber = "18")
public class GhostlyPossession extends Card {

    public GhostlyPossession() {
        target(TargetFilters.creature())
                .addStaticEffect(new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature()))
                .addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.attachedCreature()).combatOnly())
                .addStaticEffect(PreventDamageToRecipientsEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()).combatOnly());
    }
}
