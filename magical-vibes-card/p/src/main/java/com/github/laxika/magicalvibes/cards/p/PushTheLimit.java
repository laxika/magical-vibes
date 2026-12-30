package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DFT", collectorNumber = "143")
public class PushTheLimit extends Card {

    public PushTheLimit() {
        CardAnyOfPredicate mountOrVehicle = new CardAnyOfPredicate(List.of(
                new CardSubtypePredicate(CardSubtype.MOUNT),
                new CardSubtypePredicate(CardSubtype.VEHICLE)));
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(mountOrVehicle));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutAtNext(
                Triggers.endStep(ActivePlayer.ANY), Subjects.returnedThisResolution(),
                new SacrificeSelfEffect(Subjects.triggeringAll())));
        addSpellEffect(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantCardTypeEffect.adds(CardType.CREATURE),
                Subjects.controlledBy(Subjects.you(), new PermanentHasSubtypePredicate(CardSubtype.VEHICLE))));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.otherCreaturesYouControl()));
    }
}
