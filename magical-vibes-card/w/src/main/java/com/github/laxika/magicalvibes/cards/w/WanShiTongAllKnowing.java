package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.CanBlockOnlyIfAttackerMatchesPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetPermanentIntoLibraryNFromTopOrBottomEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLE", collectorNumber = "98")
@CardRegistration(set = "TLE", collectorNumber = "182")
public class WanShiTongAllKnowing extends Card {

    public WanShiTongAllKnowing() {
        target(TargetFilters.nonlandPermanent())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new PutTargetPermanentIntoLibraryNFromTopOrBottomEffect(1));
        addTrigger(new TriggerCondition(Triggers.putIntoLibrary(Triggers.NONTOKEN, ObjectRelation.ANOTHER)),
                TriggerOptions.ONE_OR_MORE, spiritToken());
    }

    private static CreateTokenEffect spiritToken() {
        PermanentPredicate spirit = new PermanentHasSubtypePredicate(CardSubtype.SPIRIT);
        return CreateTokenEffect.colorlessCreature("Spirit", 1, 1, CardSubtype.SPIRIT).withAmount(2)
                .withAbilities(List.of(
                        StaticAbility.of(SequenceEffect.of(
                        new CanBeBlockedOnlyByFilterEffect(spirit, "Spirit creatures"),
                        new CanBlockOnlyIfAttackerMatchesPredicateEffect(spirit, "Spirit creatures")
                ))));
    }
}
