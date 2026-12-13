package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "149")
public class SolitaryCell extends Card {

    private static final PermanentAllOfPredicate TARGET_PREDICATE = new PermanentAllOfPredicate(List.of(
            new PermanentNotPredicate(new PermanentIsLandPredicate()),
            new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()),
            new PermanentMaxManaValuePredicate(3)
    ));

    public SolitaryCell() {
        // "When this artifact enters, exile target nonland permanent an opponent controls with mana value
        // 3 or less until this artifact leaves the battlefield."
        target(new PermanentPredicateTargetFilter(
                TARGET_PREDICATE,
                "Target must be a nonland permanent an opponent controls with mana value 3 or less"))
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new ExileTargetPermanentUntilSourceLeavesEffect(false, TARGET_PREDICATE));

        // "{1}, {T}, Discard a legendary card: Draw a card."
        addActivatedAbility(new ActivatedAbility(true, "{1}",
                List.of(
                        new DiscardCardTypeCost(new CardSupertypePredicate(CardSupertype.LEGENDARY), "legendary"),
                        new DrawCardEffect(1)),
                "{1}, {T}, Discard a legendary card: Draw a card."));
    }
}
