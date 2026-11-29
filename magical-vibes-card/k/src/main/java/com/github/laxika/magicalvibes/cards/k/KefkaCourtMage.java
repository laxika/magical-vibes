package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsDiscardedThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "231")
@CardRegistration(set = "FIN", collectorNumber = "322")
@CardRegistration(set = "FIN", collectorNumber = "398")
@CardRegistration(set = "FIN", collectorNumber = "496")
@CardRegistration(set = "FIN", collectorNumber = "543")
public class KefkaCourtMage extends Card {

    public KefkaCourtMage() {
        setBackFaceCard(new KefkaRulerOfRuin());

        CardEffect discardTrigger = SequenceEffect.of(new DiscardEffect(1, Subjects.eachPlayer()),
                new DrawCardEffect(new CardTypesAmongCardsDiscardedThisWay()));
        addTrigger(Triggers.enters(ObjectRelation.THIS), discardTrigger);
        addTrigger(Triggers.attacks(), discardTrigger);

        addActivatedAbility(new ActivatedAbility(
                false,
                "{8}",
                List.of(
                        new SacrificePermanentsEffect(1, new PermanentTruePredicate(),
                                Subjects.eachOpponent()),
                        new TransformSelfEffect()),
                "{8}: Each opponent sacrifices a permanent of their choice. Transform Kefka. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    @Override
    public String getBackFaceClassName() {
        return "KefkaRulerOfRuin";
    }
}
