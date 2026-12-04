package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "DSK", collectorNumber = "167")
public class Anthropede extends Card {

    public Anthropede() {
        DestroyTargetPermanentEffect destroyRoom = new DestroyTargetPermanentEffect(
                new PermanentHasSubtypePredicate(CardSubtype.ROOM));
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new ChooseOneEffect(List.of(
                        new ChooseOneEffect.ChooseOneOption("Discard a card",
                                SequenceEffect.of(
                                        new DiscardEffect(1, Subjects.you()),
                                        new ConditionalEffect(HappenedThisWay.discarded(),
                                                new QueueReflexiveAbilityEffect(destroyRoom)))),
                        new ChooseOneEffect.ChooseOneOption("Pay {2}",
                                UnlessPaysEffect.youMayPay("{2}", new QueueReflexiveAbilityEffect(destroyRoom))
                                        .withPrompt("Pay {2} to destroy target Room?")))),
                "Discard a card or pay {2}?"));
    }
}
