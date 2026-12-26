package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SpeakSecrets;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "HOB", collectorNumber = "49")
public class MostDecrepitOldBird extends Card {

    public MostDecrepitOldBird() {
        setBackFaceCard(new SpeakSecrets());
        addCastingOption(new AdventureCast("{1}{U}"));
        addStaticEffect(new ConditionalEffect(
                Conditions.cardsInGraveyardAtLeast(7),
                new StaticBoostEffect(1, 1, Subjects.source())));
    }

    @Override
    public String getBackFaceClassName() {
        return "SpeakSecrets";
    }
}
