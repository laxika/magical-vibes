package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SCG", collectorNumber = "31")
@CardRegistration(set = "IMA", collectorNumber = "49")
@CardRegistration(set = "C15", collectorNumber = "91")
@CardRegistration(set = "KHC", collectorNumber = "38")
public class DayOfTheDragons extends Card {

    public DayOfTheDragons() {
        PermanentPredicate creaturesYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentControlledBySourceControllerPredicate(),
                new PermanentIsCreaturePredicate()));
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                ExileTargetPermanentEffect.all(creaturesYouControl).withSource(),
                new CreateTokenEffect(new AmountThisWay(StepKind.EXILE), "Dragon", 5, 5, CardColor.RED,
                        List.of(CardSubtype.DRAGON), Set.of(Keyword.FLYING), Set.of())));

        PermanentPredicate dragonsYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentControlledBySourceControllerPredicate(),
                new PermanentHasSubtypePredicate(CardSubtype.DRAGON)));
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), SequenceEffect.of(
                new SacrificePermanentsEffect(
                        new PermanentCount(dragonsYouControl, CountScope.CONTROLLER),
                        dragonsYouControl, Subjects.you()),
                new ReturnAllCardsExiledWithSourceEffect(true)));
    }
}
