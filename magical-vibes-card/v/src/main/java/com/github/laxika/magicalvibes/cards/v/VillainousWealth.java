package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "KTK", collectorNumber = "211")
@CardRegistration(set = "2X2", collectorNumber = "292")
@CardRegistration(set = "OTP", collectorNumber = "58")
@CardRegistration(set = "OTC", collectorNumber = "249")
@CardRegistration(set = "C20", collectorNumber = "233")
public class VillainousWealth extends Card {

    public VillainousWealth() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(ExileTopCardOfOwnLibraryEffect.of(Subjects.targetPlayer(), new XValue()));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))
                .eachWithManaValueAtMost(new XValue()));
    }
}
