package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "ECL", collectorNumber = "62")
public class OmniChangeling extends Card {

    public OmniChangeling() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withAbilities(StaticAbility.of(
                        new GrantKeywordEffect(Keyword.CHANGELING, Subjects.source())))));
    }
}
