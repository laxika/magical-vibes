package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "169")
@CardRegistration(set = "WHO", collectorNumber = "774")
@CardRegistration(set = "OTC", collectorNumber = "250")
public class WreckAndRebuild extends Card {

    public WreckAndRebuild() {
        TargetFilter artifactOrEnchantment = new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentIsEnchantmentPredicate())),
                "Target must be an artifact or enchantment");

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy target artifact or enchantment",
                        new DestroyTargetPermanentEffect(), artifactOrEnchantment),
                new ChooseOneEffect.ChooseOneOption(
                                "Mill five cards, then you may put a land card from your graveyard onto the battlefield tapped.",
                                List.of(new MillEffect(5, Subjects.you()),
                                        PutCardsOntoBattlefieldEffect.upToFromYourGraveyard(
                                                new Fixed(1),
                                                new CardTypePredicate(CardType.LAND),
                                                "a land card",
                                                PutCardsOntoBattlefieldEffect::enteringTapped))
        ))));
        addCastingOption(new FlashbackCast("{3}{R}{G}"));
    }
}
