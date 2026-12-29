package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOfSourceControllerPredicate;

import java.util.List;

@CardRegistration(set = "BRC", collectorNumber = "12")
@CardRegistration(set = "BRC", collectorNumber = "59")
public class BlastFurnaceHellkite extends Card {

    public BlastFurnaceHellkite() {
        addCastingOption(AlternateHandCast.offering("{7}{R}{R}", List.of(
                SacrificePermanentCost.of(1, new PermanentIsArtifactPredicate(), "an artifact")
        )));

        addStaticEffect(new GrantKeywordEffect(
                Keyword.DOUBLE_STRIKE,
                Subjects.allCreatures(),
                new PermanentIsAttackingOpponentOfSourceControllerPredicate()));
    }
}
