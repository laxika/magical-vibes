package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "154")
@CardRegistration(set = "WHO", collectorNumber = "438")
@CardRegistration(set = "WHO", collectorNumber = "759")
@CardRegistration(set = "WHO", collectorNumber = "1029")
public class RunForYourLife extends Card {

    public RunForYourLife() {
        // One or two target creatures gain haste and can be blocked only by creatures with haste this turn.
        target(TargetFilters.creature(), 1, 2)
                .addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.target()))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                        new PermanentHasKeywordPredicate(Keyword.HASTE), "creatures with haste"), Subjects.target()));

        addCastingOption(new GraveyardCast(null, "{2}{U}{R}", List.of(
                new ExileNCardsFromGraveyardCastingCost(null, "other cards", 4)),
                null, false, false, true));
    }
}
