package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GoadTargetCreatureUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;

@CardRegistration(set = "LTC", collectorNumber = "508")
@CardRegistration(set = "LTC", collectorNumber = "552")
public class FellBeastsShriek extends Card {

    public FellBeastsShriek() {
        // Each opponent chooses a creature they control. Tap and goad the chosen creatures.
        addSpellEffect(SequenceEffect.of(
                ChoosePermanentsEffect.eachChoosesOne(Subjects.eachOpponent(),
                        Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()),
                        "a creature"),
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)),
                GoadTargetCreatureUntilNextTurnEffect.of(Subjects.thisWay(StepKind.CHOOSE),
                        Duration.UNTIL_YOUR_NEXT_TURN)));
        addStaticEffect(SpliceEffect.ontoInstantOrSorcery("{2}{U}{R}"));
    }
}
