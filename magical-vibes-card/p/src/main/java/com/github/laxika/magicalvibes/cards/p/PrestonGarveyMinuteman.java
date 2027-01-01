package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "8")
@CardRegistration(set = "PIP", collectorNumber = "425")
@CardRegistration(set = "PIP", collectorNumber = "536")
@CardRegistration(set = "PIP", collectorNumber = "953")
public class PrestonGarveyMinuteman extends Card {

    public PrestonGarveyMinuteman() {
        target(TargetFilters.landYouControl(), 0, 1)
                .addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                        new CreateTokenAttachedToTargetEffect(settlementToken(), new PermanentIsLandPredicate()));

        addTrigger(Triggers.attacks(), new UntapPermanentsEffect(
                Subjects.controlledBy(Subjects.you(), new PermanentIsEnchantedPredicate())));
    }

    private static CreateTokenEffect settlementToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Settlement", List.of(CardColor.GREEN),
                CardSubtype.AURA)
                .withAbilities(List.of(
                        StaticAbility.of(new GrantActivatedAbilityEffect(
                        ManaAbilities.tapForAnyColor(), Subjects.attached()))))
                .enchanting(TargetFilters.land());
    }
}
