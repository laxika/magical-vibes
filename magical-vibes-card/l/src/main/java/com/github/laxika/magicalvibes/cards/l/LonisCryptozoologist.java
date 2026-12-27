package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MH2", collectorNumber = "204")
@CardRegistration(set = "MKC", collectorNumber = "215")
public class LonisCryptozoologist extends Card {

    public LonisCryptozoologist() {
        addTrigger(Triggers.enters(Triggers.NONTOKEN_CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL),
                CreateTokenEffect.ofClueToken(1));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.x(new PermanentHasSubtypePredicate(CardSubtype.CLUE)),
                        RevealTopCardOfLibraryEffect.topCards(Subjects.targetPlayerDeclaredElsewhere(), new XValue()),
                        ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.REVEAL, new CardAllOfPredicate(List.of(
                                        new CardIsPermanentPredicate(),
                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
                                        new CardMaxManaValueXPredicate()))), 1, "a nonland permanent card")
                                .pickingInSearchWindow("You may put a nonland permanent card with mana value {x} or "
                                        + "less onto the battlefield under your control. The rest go on the bottom of "
                                        + "{owner}'s library in a random order."),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                                .underControlOf(Subjects.you()),
                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.REVEAL))
                ),
                "{T}, Sacrifice X Clues: Target opponent reveals the top X cards of their library. You may "
                        + "put a nonland permanent card with mana value X or less from among them onto the "
                        + "battlefield under your control. That player puts the rest on the bottom of their "
                        + "library in a random order.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent"
                )
        ));
    }
}
