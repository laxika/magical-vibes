package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EachOpponentMaySacrificeMatchingPermanentOrLoseLifeAndControllerDrawsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "DMU", collectorNumber = "84")
@CardRegistration(set = "DMU", collectorNumber = "288")
@CardRegistration(set = "DSC", collectorNumber = "133")
@CardRegistration(set = "EOC", collectorNumber = "82")
public class BraidsArisenNightmare extends Card {

    private static final PermanentAnyOfPredicate SACRIFICEABLE_PERMANENT = new PermanentAnyOfPredicate(
            List.of(
                    new PermanentIsArtifactPredicate(),
                    new PermanentIsCreaturePredicate(),
                    new PermanentIsEnchantmentPredicate(),
                    new PermanentIsLandPredicate(),
                    new PermanentIsPlaneswalkerPredicate()));

    public BraidsArisenNightmare() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new MayEffect(
                        SequenceEffect.of(
                                new SacrificePermanentsEffect(1, SACRIFICEABLE_PERMANENT, Subjects.you()),
                                new ConditionalEffect(HappenedThisWay.sacrificed(),
                                        new EachOpponentMaySacrificeMatchingPermanentOrLoseLifeAndControllerDrawsEffect())),
                        "Sacrifice an artifact, creature, enchantment, land, or planeswalker?"));
    }
}
