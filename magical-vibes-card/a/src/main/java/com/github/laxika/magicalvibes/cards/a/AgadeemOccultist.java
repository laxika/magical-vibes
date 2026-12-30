package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.TargetGraveyardCardMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "48")
public class AgadeemOccultist extends Card {

    public AgadeemOccultist() {
        PermanentCount allies = new PermanentCount(
                new PermanentHasSubtypePredicate(CardSubtype.ALLY), CountScope.CONTROLLER);
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new ConditionalEffect(new TargetGraveyardCardMatches(
                        CardStatAmountPredicate.manaValueAtMost(allies),
                        "a card with mana value less than or equal to the number of Allies you control"),
                        PutCardsOntoBattlefieldEffect.targetFromAnOpponentsGraveyard(
                                new CardTypePredicate(CardType.CREATURE)))),
                "{T}: Put target creature card from an opponent's graveyard onto the battlefield under your control "
                        + "if its mana value is less than or equal to the number of Allies you control."));
    }
}
