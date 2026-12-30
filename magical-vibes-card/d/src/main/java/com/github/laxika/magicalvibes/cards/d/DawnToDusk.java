package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "BNG", collectorNumber = "6")
@CardRegistration(set = "C15", collectorNumber = "66")
public class DawnToDusk extends Card {

    public DawnToDusk() {
        CardEffect returnEnchantment = PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.ENCHANTMENT));
        DestroyTargetPermanentEffect destroyEnchantment = new DestroyTargetPermanentEffect();
        PermanentPredicateTargetFilter enchantmentTarget = new PermanentPredicateTargetFilter(
                new PermanentIsEnchantmentPredicate(),
                "Target must be an enchantment.");

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target enchantment card from your graveyard to your hand",
                        returnEnchantment),
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy target enchantment",
                        destroyEnchantment,
                        enchantmentTarget),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target enchantment card from your graveyard to your hand and destroy target enchantment",
                        List.<CardEffect>of(returnEnchantment, destroyEnchantment),
                        List.of(enchantmentTarget))
        )));
    }
}
