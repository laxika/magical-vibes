package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetPermanentIntoLibraryNFromTopEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "219")
@CardRegistration(set = "MOM", collectorNumber = "303")
public class BorborygmosAndFblthp extends Card {

    public BorborygmosAndFblthp() {
        SequenceEffect drawAndDiscard = SequenceEffect.of(
                new DrawCardEffect(1),
                DiscardAnyNumberEffect.matching(new CardTypePredicate(CardType.LAND), "land cards"),
                new ConditionalEffect(new HappenedThisWay(StepKind.DISCARD),
                        QueueReflexiveAbilityEffect.withEventValue(
                                DealDamageEffect.toTargetCreature(new Scaled(new EventValue(), 2)),
                                new AmountThisWay(StepKind.DISCARD))));
        addTrigger(Triggers.enters(ObjectRelation.THIS), drawAndDiscard);
        addTrigger(Triggers.attacks(), drawAndDiscard);

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{U}",
                List.of(PutTargetPermanentIntoLibraryNFromTopEffect.self(2)),
                "{1}{U}: Put Borborygmos and Fblthp into its owner's library third from the top."));
    }
}
