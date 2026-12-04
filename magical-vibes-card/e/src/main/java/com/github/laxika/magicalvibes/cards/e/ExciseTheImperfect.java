package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.TargetManaValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MOC", collectorNumber = "14")
@CardRegistration(set = "MOC", collectorNumber = "101")
public class ExciseTheImperfect extends Card {

    public ExciseTheImperfect() {
        // Its controller incubates X, where X is the exiled permanent's mana value as it last existed on the
        // battlefield: the Incubator token enters with X +1/+1 counters.
        target(TargetFilters.nonlandPermanent())
                .addSpellEffect(new ExileTargetPermanentEffect())
                .addSpellEffect(new CreateXTokenWithXCountersEffect(
                        incubatorToken().forController(Subjects.controllerOf(Subjects.target())),
                        new TargetManaValue(), CounterType.PLUS_ONE_PLUS_ONE, true));
    }

    private static CreateTokenEffect incubatorToken() {
        ActivatedAbility transform = new ActivatedAbility(
                false,
                "{2}",
                List.of(new TransformSelfEffect()),
                "{2}: Transform this token."
        );
        return new CreateTokenEffect(
                CardType.ARTIFACT, 1, "Incubator", 0, 0, null, null,
                List.of(CardSubtype.INCUBATOR), Set.of(), Set.of(), false, false, List.of(), List.of(transform),
                false, false, false, 0, Set.of()
        );
    }
}
