package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceAsAuraEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KHM", collectorNumber = "185")
@CardRegistration(set = "KHM", collectorNumber = "365")
public class OldGrowthTroll extends Card {

    public OldGrowthTroll() {
        ControlledPermanentPredicateTargetFilter forestYouControl = new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.FOREST),
                "Target must be a Forest you control");

        addTrigger(Triggers.dies(new PermanentIsCreaturePredicate(), ObjectRelation.THIS),
                new ReturnSourceAsAuraEffect(forestYouControl));

        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(true, null,
                        List.of(new AwardManaEffect(ManaColor.GREEN, 2)),
                        "{T}: Add {G}{G}."),
                Subjects.attached()));

        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(true, "{1}",
                        List.of(
                                new SacrificeSelfCost(),
                                CreateTokenEffect.creature("Troll Warrior", 4, 4, CardColor.GREEN,
                                        CardSubtype.TROLL, CardSubtype.WARRIOR)
                                        .withKeywords(Keyword.TRAMPLE).tapped()),
                        "{1}, {T}, Sacrifice this land: Create a tapped 4/4 green Troll Warrior creature token with trample."),
                Subjects.attached()));
    }
}
