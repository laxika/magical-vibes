package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTP", collectorNumber = "30")
@CardRegistration(set = "SOC", collectorNumber = "282")
@CardRegistration(set = "C21", collectorNumber = "65")
@CardRegistration(set = "EOC", collectorNumber = "103")
public class PestInfestation extends Card {

    public PestInfestation() {
        PermanentPredicate artifactOrEnchantment = new PermanentAnyOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentIsEnchantmentPredicate()
        ));

        targetUpTo(new XValue(), new PermanentPredicateTargetFilter(
                artifactOrEnchantment,
                "Target must be an artifact or enchantment"
        ), Integer.MAX_VALUE).addSpellEffect(DestroyTargetPermanentEffect.eachTarget());

        addSpellEffect(
                CreateTokenEffect.creature("Pest", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN), CardSubtype.PEST)
                        .withAmount(new Scaled(new XValue(), 2))
                        .withAbilities(List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), new GainLifeEffect(1)))));
    }
}
