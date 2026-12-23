package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "SOM", collectorNumber = "141")
@CardRegistration(set = "MM2", collectorNumber = "204")
public class ChimericMass extends Card {

    public ChimericMass() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.CHARGE, new XValue()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(new AnimatePermanentsEffect(
                        new CountersOnSource(CounterType.CHARGE), new CountersOnSource(CounterType.CHARGE),
                        List.of(CardSubtype.CONSTRUCT), Set.of(), null, Set.of(),
                        Subjects.source(), Duration.UNTIL_END_OF_TURN, null, Set.of(), false, true)
                                .asArtifactCreature()),
                "{1}: Until end of turn, Chimeric Mass becomes a Construct artifact creature with \"This creature's power and toughness are each equal to the number of charge counters on it.\""
        ));
    }
}
