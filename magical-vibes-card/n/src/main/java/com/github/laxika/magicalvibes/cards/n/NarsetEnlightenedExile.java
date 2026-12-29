package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MAT", collectorNumber = "38")
@CardRegistration(set = "MAT", collectorNumber = "88")
@CardRegistration(set = "MAT", collectorNumber = "138")
@CardRegistration(set = "MAT", collectorNumber = "173")
@CardRegistration(set = "MAT", collectorNumber = "217")
public class NarsetEnlightenedExile extends Card {

    private static final CardAllOfPredicate NONCREATURE_NONLAND_BELOW_POWER = new CardAllOfPredicate(List.of(
            new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)),
            new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
            new CardManaValueLessThanSourcePowerPredicate()));

    public NarsetEnlightenedExile() {
        addStaticEffect(new GrantKeywordEffect(Keyword.PROWESS, Subjects.creaturesYouControl()));

        target(new GraveyardCardPredicateTargetFilter(
                NONCREATURE_NONLAND_BELOW_POWER, GraveyardSearchScope.ALL_GRAVEYARDS))
                .addTrigger(Triggers.attacks(),
                        SequenceEffect.of(
                                ExileCardsEffect.cards(Subjects.targetCard(NONCREATURE_NONLAND_BELOW_POWER,
                                        GraveyardSearchScope.ALL_GRAVEYARDS)),
                                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))));
    }
}
