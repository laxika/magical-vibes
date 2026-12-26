package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;


@CardRegistration(set = "YSOS", collectorNumber = "12")
public class VariableSolutions extends Card {

    public VariableSolutions() {
        addSpellEffect(new ConditionalEffect(
                spellXEquals(1), new SeekLibraryEffect(1, CardPredicateUtils.basicLand(),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED)));
        addSpellEffect(new ConditionalEffect(
                spellXEquals(2), new SacrificePermanentsEffect(
                        1, new PermanentIsArtifactPredicate(), Subjects.eachOpponent())));
        addSpellEffect(new ConditionalEffect(
                spellXEquals(3), ConjureCardsEffect.atRandomWithManaValue(
                        CardType.CREATURE, new XValue(), ConjureDestination.ontoBattlefield())));

        addSpellEffect(new ConditionalEffect(Conditions.xAtLeast(4), new GainLifeEffect(2)));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(4), new SeekLibraryEffect(1, CardPredicateUtils.basicLand(),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED)));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(4), new SacrificePermanentsEffect(
                        1, new PermanentIsArtifactPredicate(), Subjects.eachOpponent())));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(4), ConjureCardsEffect.atRandomWithManaValue(
                        CardType.CREATURE, new XValue(), ConjureDestination.ontoBattlefield())));
    }

    private static Condition spellXEquals(int value) {
        return AmountComparison.exactly(new XValue(), value);
    }
}
