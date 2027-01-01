package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceClassLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryType;
import com.github.laxika.magicalvibes.model.effect.ClassLevelUpEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceTokenSubtypeCreationEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BLC", collectorNumber = "36")
public class FishersTalent extends Card {

    public FishersTalent() {
        CreateTokenEffect fishToken = CreateTokenEffect.creature("Fish", 1, 1, CardColor.BLUE, CardSubtype.FISH);

        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                new ConditionalEffect(
                        new TopCardOfLibraryType(CardType.LAND),
                        new MayEffect(
                                SequenceEffect.of(
                                        new RevealTopCardOfLibraryEffect(Subjects.you()),
                                        fishToken),
                                "Reveal the land card?")),
                new DrawCardEffect(1)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{G}{U}",
                List.of(new ClassLevelUpEffect(2)),
                "Gain the next level as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withActivationCondition(
                new NotCondition(new SourceClassLevelAtLeast(2)),
                "this Class is level 1"));

        addStaticEffect(new ReplaceTokenSubtypeCreationEffect(
                CardSubtype.FISH,
                CreateTokenEffect.creature("Shark", 3, 3, CardColor.BLUE, CardSubtype.SHARK),
                2));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{G}{U}",
                List.of(new ClassLevelUpEffect(3)),
                "Gain the next level as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withActivationCondition(
                new AllOf(List.of(
                        new SourceClassLevelAtLeast(2),
                        new NotCondition(new SourceClassLevelAtLeast(3)))),
                "this Class is level 2"));

        addStaticEffect(new ReplaceTokenSubtypeCreationEffect(
                CardSubtype.SHARK,
                CreateTokenEffect.creature("Octopus", 8, 8, CardColor.BLUE, CardSubtype.OCTOPUS),
                3));
    }
}
