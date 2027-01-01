package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "NEO", collectorNumber = "178")
@CardRegistration(set = "WOC", collectorNumber = "122")
public class CarefulCultivation extends Card {

    public CarefulCultivation() {
        var creature = new PermanentIsCreaturePredicate();
        var artifactOrCreature = new PermanentAnyOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                creature));

        CreateTokenEffect humanMonk =
                CreateTokenEffect.creature("Human Monk", 1, 1, CardColor.GREEN, CardSubtype.HUMAN, CardSubtype.MONK)
                        .withActivatedAbilities(List.of(new ActivatedAbility(
                        true, null,
                        List.of(new AwardManaEffect(ManaColor.GREEN)),
                        "{T}: Add {G}."
                )));

        target(new PermanentPredicateTargetFilter(artifactOrCreature,
                "Target must be an artifact or creature"))
                .addStaticEffect(new EnchantedPermanentConditionalEffect(
                        creature,
                        new StaticBoostEffect(1, 3, Subjects.attachedCreature()),
                        null))
                .addStaticEffect(new EnchantedPermanentConditionalEffect(
                        creature,
                        new GrantKeywordEffect(Keyword.REACH, Subjects.attachedCreature()),
                        null))
                .addStaticEffect(new EnchantedPermanentConditionalEffect(
                        creature,
                        new GrantActivatedAbilityEffect(
                                new ActivatedAbility(true, null,
                                        List.of(new AwardManaEffect(ManaColor.GREEN, 2)),
                                        "{T}: Add {G}{G}."),
                                Subjects.attachedCreature()),
                        null));

        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{1}{G}",
                List.of(humanMonk),
                "Channel — {1}{G}, Discard this card: Create a 1/1 green Human Monk creature token "
                        + "with \"{T}: Add {G}.\""
        ));
    }
}
