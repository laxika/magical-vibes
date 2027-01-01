package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "187")
@CardRegistration(set = "MOM", collectorNumber = "371")
public class GlisteningDawn extends Card {

    public GlisteningDawn() {
        PermanentCount landsYouControl = new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER);
        addSpellEffect(new CreateXTokenWithXCountersEffect(
                incubatorToken(), landsYouControl, CounterType.PLUS_ONE_PLUS_ONE));
        addSpellEffect(new CreateXTokenWithXCountersEffect(
                incubatorToken(), landsYouControl, CounterType.PLUS_ONE_PLUS_ONE));
    }

    private static CreateTokenEffect incubatorToken() {
        ActivatedAbility transform = new ActivatedAbility(
                false,
                "{2}",
                List.of(new TransformSelfEffect()),
                "{2}: Transform this token."
        );
        return CreateTokenEffect.artifact("Incubator").withActivatedAbilities(List.of(transform));
    }
}
