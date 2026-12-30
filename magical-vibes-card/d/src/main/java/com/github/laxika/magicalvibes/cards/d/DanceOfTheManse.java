package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "186")
@CardRegistration(set = "ELD", collectorNumber = "377")
@CardRegistration(set = "SLD", collectorNumber = "2104")
@CardRegistration(set = "NEC", collectorNumber = "136")
public class DanceOfTheManse extends Card {

    public DanceOfTheManse() {
        CardAllOfPredicate nonAuraEnchantment = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.ENCHANTMENT),
                new CardNotPredicate(new CardIsAuraPredicate())));
        CardAnyOfPredicate artifactOrNonAuraEnchantment = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.ARTIFACT), nonAuraEnchantment));
        CardAllOfPredicate eligibleCard = new CardAllOfPredicate(List.of(
                artifactOrNonAuraEnchantment, new CardMaxManaValueXPredicate()));

        PutCardsOntoBattlefieldEffect returned = new PutCardsOntoBattlefieldEffect(Subjects.targetGraveyardCards(
                eligibleCard, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new XValue()));
        addSpellEffect(new ConditionalReplacementEffect(Conditions.xAtLeast(6), returned, returned.enteringWith(
                new GrantCardTypeEffect(CardType.CREATURE, Subjects.target()),
                new SetBasePowerToughnessEffect(4, 4, Subjects.target(), Duration.PERMANENT))));
    }
}
