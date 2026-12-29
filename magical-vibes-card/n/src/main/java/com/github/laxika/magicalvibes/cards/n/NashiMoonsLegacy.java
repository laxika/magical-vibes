package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MAT", collectorNumber = "39")
@CardRegistration(set = "MAT", collectorNumber = "89")
@CardRegistration(set = "MAT", collectorNumber = "139")
@CardRegistration(set = "MAT", collectorNumber = "174")
@CardRegistration(set = "MAT", collectorNumber = "218")
public class NashiMoonsLegacy extends Card {

    private static final CardAnyOfPredicate LEGENDARY_OR_RAT = new CardAnyOfPredicate(List.of(
            new CardSupertypePredicate(CardSupertype.LEGENDARY),
            new CardSubtypePredicate(CardSubtype.RAT)));

    public NashiMoonsLegacy() {
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(1));

        GraveyardSearchScope ownGraveyard = GraveyardSearchScope.CONTROLLERS_GRAVEYARD;
        target(new GraveyardCardPredicateTargetFilter(LEGENDARY_OR_RAT, ownGraveyard), 0, 1)
                .addTrigger(Triggers.attacks(),
                        SequenceEffect.of(
                                ExileCardsEffect.cards(Subjects.targetGraveyardCards(LEGENDARY_OR_RAT,
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)),
                                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE)).payingItsCosts()));
    }
}
