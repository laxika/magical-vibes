package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MB1", collectorNumber = "33")
public class VisitorFromPlanetQ extends Card {

    public VisitorFromPlanetQ() {
        // All creature cards you own with flash are instants in addition to their other types.
        addStaticEffect(new GrantCardTypeEffect(CardType.INSTANT, Subjects.allPermanents(),
                new PermanentAllOfPredicate(List.of(
                        new PermanentOwnedBySourceControllerPredicate(),
                        new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasKeywordPredicate(Keyword.FLASH, true))),
                Subjects.cardsOutsideTheBattlefield(Subjects.you(), null, new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardKeywordPredicate(Keyword.FLASH))))));
        addTrigger(Triggers.youCastSpell().withTwoOrMoreCardTypes(),
                new MayEffect(SequenceEffect.of(
                        new DrawCardEffect(1),
                        new DiscardEffect(1, Subjects.you())), "Draw a card, then discard a card?"));
    }
}
