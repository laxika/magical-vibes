package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenLinkedToCardsExiledThisWayEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Map;
import java.util.Set;

@CardRegistration(set = "STX", collectorNumber = "192")
@CardRegistration(set = "SOC", collectorNumber = "314")
public class HofriGhostforge extends Card {

    public HofriGhostforge() {
        addStaticEffect(new StaticBoostEffect(1, 1,
                Set.of(Keyword.TRAMPLE, Keyword.HASTE), Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SPIRIT)));

        // "Exile it. If you do, create a token that's a copy of that creature, except it's a Spirit in addition to its
        // other types and it has 'When this token leaves the battlefield, return the exiled card to its owner's
        // graveyard.'": a copy of the creature as it last existed on the battlefield (ruling), linked to the card
        // exiled this way; a copy of the token has the ability but no link, so it returns nothing (ruling).
        addTrigger(Triggers.nontokenCreatureDies(ObjectRelation.ANOTHER_YOU_CONTROL), SequenceEffect.of(
                ExileGraveyardCardsEffect.cards(Subjects.triggeringCards()),
                new ConditionalEffect(HappenedThisWay.exiled(),
                        new CreateTokenLinkedToCardsExiledThisWayEffect(spiritCopy().ofTriggeringPermanent()))));
    }

    private static CreateTokenCopyOfTargetPermanentEffect spiritCopy() {
        return new CreateTokenCopyOfTargetPermanentEffect(List.of(CardSubtype.SPIRIT), Set.of(), null, null, Map.of(),
                false, false, false, false, false, false, null, Set.of(), false,
                List.of(new TriggeredAbility(Triggers.leavesBattlefield(ObjectRelation.THIS),
                        new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.exiledWithSource()))),
                List.of(), false, false, new Fixed(1), false, Set.of(), false);
    }
}
