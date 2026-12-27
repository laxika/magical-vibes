package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.AddOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "1050")
public class PirImaginativeRascal extends Card {

    private static final String TOOTHY = "Toothy, Imaginary Friend";

    public PirImaginativeRascal() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new SearchLibraryEffect(new CardNamedPredicate(TOOTHY))
                        .searchedBy(Subjects.targetPlayer()),
                "Have target player put Toothy into their hand from their library?",
                null,
                MayChoicePlayer.TARGET_PLAYER));
        addStaticEffect(AddOnePlusOneCountersEffect.plusOne(CounterType.ANY, AddOnePlusOneCountersEffect.youControl()));
    }
}
