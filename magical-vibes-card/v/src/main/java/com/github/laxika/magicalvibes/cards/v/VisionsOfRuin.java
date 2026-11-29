package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongOwnedCommandersInPlay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnFlashbackCostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

@CardRegistration(set = "MIC", collectorNumber = "36")
@CardRegistration(set = "MIC", collectorNumber = "74")
public class VisionsOfRuin extends Card {

    public VisionsOfRuin() {
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsArtifactPredicate(), Subjects.eachOpponent()));
        addSpellEffect(CreateTokenEffect.ofTreasureToken(new AmountThisWay(StepKind.SACRIFICE)));
        addStaticEffect(new ReduceOwnFlashbackCostEffect(new GreatestManaValueAmongOwnedCommandersInPlay()));
        addCastingOption(new FlashbackCast("{8}{R}{R}"));
    }
}
