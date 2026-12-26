package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EncoreEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardSubjectCount;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachDiscardsOrSacrificesEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "EOC", collectorNumber = "8")
@CardRegistration(set = "EOC", collectorNumber = "28")
public class EumidianWastewaker extends Card {

    public EumidianWastewaker() {
        CardPredicate land = new CardTypePredicate(CardType.LAND);
        addTrigger(Triggers.attacks(), SequenceEffect.of(
                new EachDiscardsOrSacrificesEffect(Subjects.allOf(Subjects.you(), Subjects.defendingPlayer())),
                new DrawCardEffect(new CardSubjectCount(Subjects.inAGraveyard(Subjects.allOf(
                        Subjects.cardsThisWay(StepKind.DISCARD, land),
                        Subjects.cardsThisWay(StepKind.SACRIFICE, land)))))));
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{6}{B}{B}",
                List.of(new ExileSelfFromGraveyardCost(), new EncoreEffect()),
                "Encore {6}{B}{B}",
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
