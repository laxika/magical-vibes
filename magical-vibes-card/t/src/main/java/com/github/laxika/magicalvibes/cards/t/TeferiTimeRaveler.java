package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastOrActivateDuringYourTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "221")
@CardRegistration(set = "SLD", collectorNumber = "252")
@CardRegistration(set = "SLD", collectorNumber = "526")
@CardRegistration(set = "RVR", collectorNumber = "232")
@CardRegistration(set = "MB2", collectorNumber = "91")
@CardRegistration(set = "BLC", collectorNumber = "92")
public class TeferiTimeRaveler extends Card {

    public TeferiTimeRaveler() {
        addStaticEffect(OpponentsCantCastOrActivateDuringYourTurnEffect.onlyAtSorceryTiming(Subjects.eachOpponent()));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(GrantStaticEffectToPlayerEffect.untilYourNextTurn(
                        new GrantFlashToCardTypeEffect(new CardTypePredicate(CardType.SORCERY)))),
                "+1: Until your next turn, you may cast sorcery spells as though they had flash."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(ReturnToHandEffect.target(), new DrawCardEffect(1)),
                "−3: Return up to one target artifact, creature, or enchantment to its owner's hand. Draw a card.",
                new PermanentPredicateTargetFilter(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate(),
                                new PermanentIsEnchantmentPredicate()
                        )),
                        "Target must be an artifact, creature, or enchantment"
                ),
                -3,
                null,
                null,
                List.of(),
                0,
                1
        ));
    }
}
