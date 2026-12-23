package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SpellXAtLeast;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

import java.util.List;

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

        addSpellEffect(new ConditionalEffect(new SpellXAtLeast(4), new GainLifeEffect(2)));
        addSpellEffect(new ConditionalEffect(
                new SpellXAtLeast(4), new SeekLibraryEffect(1, CardPredicateUtils.basicLand(),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED)));
        addSpellEffect(new ConditionalEffect(
                new SpellXAtLeast(4), new SacrificePermanentsEffect(
                        1, new PermanentIsArtifactPredicate(), Subjects.eachOpponent())));
        addSpellEffect(new ConditionalEffect(
                new SpellXAtLeast(4), ConjureCardsEffect.atRandomWithManaValue(
                        CardType.CREATURE, new XValue(), ConjureDestination.ontoBattlefield())));
    }

    private static AllOf spellXEquals(int value) {
        return new AllOf(List.of(
                new SpellXAtLeast(value),
                new NotCondition(new SpellXAtLeast(value + 1))));
    }
}
