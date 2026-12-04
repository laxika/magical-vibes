package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.amount.TotalManaValueOfCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ZNR", collectorNumber = "39")
@CardRegistration(set = "MB2", collectorNumber = "18")
@CardRegistration(set = "SOC", collectorNumber = "173")
@CardRegistration(set = "BLC", collectorNumber = "154")
@CardRegistration(set = "M3C", collectorNumber = "172")
public class SkyclaveApparition extends Card {

    public SkyclaveApparition() {
        PermanentPredicate targetPredicate = new PermanentAllOfPredicate(List.of(
                new PermanentNotPredicate(new PermanentIsLandPredicate()),
                new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()),
                new PermanentMaxManaValuePredicate(4)
        ));
        target(new PermanentPredicateTargetFilter(
                targetPredicate,
                "Target must be a nonland, nontoken permanent you don't control with mana value 4 or less"
        ), 0, 1).addTrigger(Triggers.enters(ObjectRelation.THIS),
                new ExileTargetPermanentEffect().withSource());

        // "The exiled card's owner creates an X/X ... where X is the mana value of the exiled card": each owner of a card
        // exiled with it creates one token, sized by the total mana value of all those cards (the card's ruling).
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                new CreateTokenEffect("Illusion", new TotalManaValueOfCardsExiledWithSource(),
                        new TotalManaValueOfCardsExiledWithSource(), CardColor.BLUE,
                        List.of(CardSubtype.ILLUSION), Set.of(), Set.of())
                        .forController(Subjects.ownersOf(Subjects.exiledWithSource())));
    }
}
