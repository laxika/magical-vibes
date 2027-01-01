package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.g.GhastlyMimicry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.DisturbCast;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "VOW", collectorNumber = "68")
@CardRegistration(set = "DBL", collectorNumber = "335")
public class MirrorhallMimic extends Card {

    public MirrorhallMimic() {
        setBackFaceCard(new GhastlyMimicry());

        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withSubtypes(CardSubtype.SPIRIT)));
        addCastingOption(new DisturbCast("{3}{U}{U}"));
    }

    @Override
    public String getBackFaceClassName() {
        return "GhastlyMimicry";
    }
}
