package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DSK", collectorNumber = "236")
public class TheSwarmweaver extends Card {

    public TheSwarmweaver() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new CreateTokenEffect(2, "Insect", 1, 1, CardColor.BLACK,
                        Set.of(CardColor.BLACK, CardColor.GREEN), List.of(CardSubtype.INSECT),
                        Set.of(Keyword.FLYING), Set.of()));

        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new StaticBoostEffect(1, 1, Set.of(Keyword.DEATHTOUCH),
                        Subjects.permanentsYouControl(),
                        new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.INSECT, CardSubtype.SPIDER)))));
    }
}
