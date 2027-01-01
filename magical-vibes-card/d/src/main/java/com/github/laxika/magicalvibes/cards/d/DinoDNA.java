package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "REX", collectorNumber = "20")
@CardRegistration(set = "REX", collectorNumber = "45")
public class DinoDNA extends Card {

    public DinoDNA() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        GraveyardSearchScope allGraveyards = GraveyardSearchScope.ALL_GRAVEYARDS;

        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        ExileCardsEffect.cards(Subjects.targetCard(creatureCard, GraveyardSearchScope.ALL_GRAVEYARDS))
                                .imprintingOnSource()),
                "{1}, {T}: Exile target creature card from a graveyard. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));

        CreateTokenCopyOfTargetPermanentEffect tokenCopy = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                .except(CopyExceptions.withBasePowerToughness(6, 6).alsoACreatureOfTypes(CardSubtype.DINOSAUR)
                .alsoOfColor(CardColor.GREEN).alsoWithKeywords(Keyword.TRAMPLE));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{6}",
                List.of(CreateTokenCopyOfCardEffect.of(
                        Subjects.targetCardExiledWithSource(creatureCard), tokenCopy)),
                "{6}: Create a token that's a copy of target creature card exiled with this artifact, except it's a 6/6 green Dinosaur creature with trample. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
