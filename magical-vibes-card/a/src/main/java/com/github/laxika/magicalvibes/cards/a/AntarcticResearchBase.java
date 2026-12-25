package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "567")
public class AntarcticResearchBase extends Card {

    public AntarcticResearchBase() {
        CreateTokenEffect clue = CreateTokenEffect.ofClueToken(1);
        addTrigger(Triggers.planeswalkToThis(), clue);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), clue);

        PermanentCount artifactsYouControl = new PermanentCount(
                new PermanentIsArtifactPredicate(), CountScope.CONTROLLER);
        target(TargetFilters.creatureYouControl()).addTrigger(Triggers.chaosEnsues(),
                SequenceEffect.of(
                        new PutCountersEffect(
                                CounterType.PLUS_ONE_PLUS_ONE,
                                artifactsYouControl),
                        new GrantStaticEffectToPermanentsEffect(
                                GrantSubtypeEffect.adds(CardSubtype.PLANT), Subjects.target())));
    }
}
