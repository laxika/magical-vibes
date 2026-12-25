package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BOK", collectorNumber = "151")
public class GenjuOfTheRealm extends Card {

    public GenjuOfTheRealm() {
        target(TargetFilters.land());
        addActivatedAbility(new ActivatedAbility(false, "{2}", List.of(
                new AnimatePermanentsEffect(8, 12, List.of(CardSubtype.SPIRIT),
                        Set.of(Keyword.TRAMPLE), null, Set.of(), Subjects.attached(),
                        Duration.UNTIL_END_OF_TURN),
                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSupertypeEffect.adds(CardSupertype.LEGENDARY),
                        Subjects.attached())
        ), "Enchanted land becomes a legendary 8/12 Spirit creature with trample until end of turn. It's still a land."));
        addTrigger(Triggers.dies(ObjectRelation.ENCHANTED), new MayEffect(
                new PutCardsIntoHandEffect(Subjects.sourceCard()),
                "Return Genju of the Realm to your hand?"));
    }
}
