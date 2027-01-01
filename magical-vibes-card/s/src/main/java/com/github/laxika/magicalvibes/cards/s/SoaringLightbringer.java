package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DSC", collectorNumber = "11")
@CardRegistration(set = "DSC", collectorNumber = "42")
public class SoaringLightbringer extends Card {

    public SoaringLightbringer() {
        var enchantmentCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsEnchantmentPredicate(),
                new PermanentIsCreaturePredicate()));
        addStaticEffect(new GrantKeywordEffect(
                Keyword.FLYING, Subjects.otherCreaturesYouControl(), enchantmentCreature));

        CreateTokenEffect glimmerToken =
                CreateTokenEffect.creature("Glimmer", 1, 1, CardColor.WHITE, CardSubtype.GLIMMER)
                        .withTypes(CardType.ENCHANTMENT).tappedAndAttacking();
        addTrigger(Triggers.youAttackPlayer(),
                glimmerToken.attacking(Subjects.defendingPlayer()));
    }
}
