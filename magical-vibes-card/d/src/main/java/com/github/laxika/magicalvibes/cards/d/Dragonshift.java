package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.Overloaded;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.SetAllOwnCreaturesBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

/**
 * Until end of turn, target creature you control becomes a blue and red Dragon with base power
 * and toughness 4/4, loses all abilities, and gains flying.
 * <p>
 * Overload {3}{U}{U}{R}{R} (CR 702.96a): paying the overload cost changes "target" to "each", so
 * every creature its controller controls is transformed and, per CR 702.96b, no targets are chosen.
 * <p>
 * The ability loss is applied before the flying grant so the freshly granted flying survives it
 * (CR 613.1f layer 6, applied in timestamp order per CR 613.7).
 */
@CardRegistration(set = "DGM", collectorNumber = "66")
public class Dragonshift extends Card {

    public Dragonshift() {
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}{U}{U}{R}{R}"))));
        addSpellEffect(new ConditionalReplacementEffect(
                new Overloaded(),
                new LosesAllAbilitiesEffect(Subjects.target(), Duration.UNTIL_END_OF_TURN),
                new LosesAllAbilitiesEffect(Subjects.creaturesYouControl(), Duration.UNTIL_END_OF_TURN)));
        addSpellEffect(new ConditionalReplacementEffect(
                new Overloaded(),
                BecomeColorsEffect.of(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                BecomeColorsEffect.of(CardColor.BLUE, Subjects.creaturesYouControl(), Duration.UNTIL_END_OF_TURN)));
        addSpellEffect(new ConditionalReplacementEffect(
                new Overloaded(),
                BecomeColorsEffect.inAddition(CardColor.RED, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                BecomeColorsEffect.inAddition(CardColor.RED, Subjects.creaturesYouControl(), Duration.UNTIL_END_OF_TURN)));
        addSpellEffect(new ConditionalReplacementEffect(
                new Overloaded(),
                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.becomes(CardSubtype.DRAGON),
                        Subjects.target()),
                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.becomes(CardSubtype.DRAGON),
                        Subjects.creaturesYouControl())));
        addSpellEffect(new ConditionalReplacementEffect(
                new Overloaded(),
                new SetBasePowerToughnessEffect(4, 4),
                new SetAllOwnCreaturesBasePowerToughnessEffect(4, 4)));
        addSpellEffect(new ConditionalReplacementEffect(
                new Overloaded(),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.target()),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.otherCreaturesYouControl())));
        target(TargetFilters.creatureYouControl());
    }
}
