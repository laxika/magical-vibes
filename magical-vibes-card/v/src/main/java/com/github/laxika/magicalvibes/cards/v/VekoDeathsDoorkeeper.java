package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAlternateCastEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantCardCharacteristicsEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallySetSourceBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YMKM", collectorNumber = "30")
public class VekoDeathsDoorkeeper extends Card {

    public VekoDeathsDoorkeeper() {
        // Extort.
        addTrigger(Triggers.youCastSpell().anySpell(),
                UnlessPaysEffect.youMayPay("{W/B}", new LoseLifeEffect(1, Subjects.eachOpponent(), true))
                        .withPrompt("Pay {W/B} to extort?"));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{0}",
                List.of(
                        new SacrificePermanentCost(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.SPIRIT))
                                )),
                                "a non-Spirit creature",
                                false
                        ),
                        ReturnCardFromGraveyardEffect.builder()
                                .destination(GraveyardChoiceDestination.HAND)
                                .filter(new CardTypePredicate(CardType.CREATURE))
                                .targetGraveyard(true)
                                .build(),
                        PerpetuallyGrantCardCharacteristicsEffect.becomingCreatureTypes(Set.of(CardSubtype.SPIRIT))
                                .to(Subjects.cardsThisWay(StepKind.RETURN)),
                        PerpetuallySetSourceBasePowerToughnessEffect.toCards(
                                Subjects.cardsThisWay(StepKind.RETURN), 1, 1),
                        PerpetuallyGrantAlternateCastEffect.ratherThanManaCost(
                                Subjects.cardsThisWay(StepKind.RETURN), new ManaCastingCost("{W/B}"))
                ),
                "{T}, Sacrifice a non-Spirit creature: Return target creature card from your graveyard to "
                        + "your hand. It perpetually becomes a Spirit, has base power and toughness 1/1, "
                        + "and gains \"You may pay {W/B} rather than pay this spell's mana cost.\" Activate "
                        + "only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
