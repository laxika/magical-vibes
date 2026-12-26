package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

public class MaliciousInvader extends Card {

    public MaliciousInvader() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.HUMAN))),
                new StaticBoostEffect(2, 0, Subjects.source())));
    }
}
