package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyChangeCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueLessThanXPredicate;

import java.util.List;

@CardRegistration(set = "YLCI", collectorNumber = "8")
public class PlunderersPrize extends Card {

    private static final CardAllOfPredicate NONLAND_ARTIFACT = new CardAllOfPredicate(List.of(
            new CardTypePredicate(CardType.ARTIFACT),
            new CardNotPredicate(new CardTypePredicate(CardType.LAND))));

    public PlunderersPrize() {
        addSpellEffect(new SeekLibraryEffect(new Fixed(1), NONLAND_ARTIFACT, LibrarySearchDestination.BATTLEFIELD,
                new ManaValueBound(false, 0)));
        addSpellEffect(new ConditionalEffect(
                HappenedThisWay.toA(StepKind.SEEK, new PermanentManaValueLessThanXPredicate()),
                SequenceEffect.of(
                        new PerpetuallyChangeCastCostEffect(Subjects.sourceObjectCard(), 1),
                        ReturnToHandEffect.selfSpell())));
    }
}
