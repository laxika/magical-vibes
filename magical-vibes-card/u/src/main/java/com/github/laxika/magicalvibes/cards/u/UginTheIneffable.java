package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEventTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WAR", collectorNumber = "2")
@CardRegistration(set = "SLD", collectorNumber = "502")
@CardRegistration(set = "SLD", collectorNumber = "1243")
@CardRegistration(set = "M3C", collectorNumber = "160")
public class UginTheIneffable extends Card {

    public UginTheIneffable() {
        addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                new CardIsColorlessPredicate(), 2, CostModificationScope.SELF));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(
                        ExileTopCardOfOwnLibraryEffect.of(Subjects.you()).exiledFaceDown().lookedAtByExiler(),
                        CreateTokenEffect.colorlessCreature("Spirit", 2, 2, CardSubtype.SPIRIT),
                        RegisterDelayedEventTriggerEffect.whenLeaves(Subjects.createdThisResolution(),
                                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE)))),
                "+1: Exile the top card of your library face down and look at it. Create a 2/2 colorless Spirit creature token. When that token leaves the battlefield, put the exiled card into your hand."
        ));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(new DestroyTargetPermanentEffect()),
                "−3: Destroy target permanent that's one or more colors.",
                new PermanentPredicateTargetFilter(
                        new PermanentColorInPredicate(Set.of(
                                CardColor.WHITE, CardColor.BLUE, CardColor.BLACK, CardColor.RED, CardColor.GREEN
                        )),
                        "Target must be a colored permanent"
                )
        ));
    }
}
