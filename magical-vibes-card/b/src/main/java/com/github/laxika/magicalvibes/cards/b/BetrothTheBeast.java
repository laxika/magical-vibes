package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class BetrothTheBeast extends Card {

    public BetrothTheBeast() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(new CreateTokenAttachedToTargetEffect(royalRoleToken()));
    }

    private static CreateTokenEffect royalRoleToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Royal", CardSubtype.AURA, CardSubtype.ROLE)
                .withAbilities(List.of(
                        StaticAbility.of(SequenceEffect.of(
                        new StaticBoostEffect(1, 1, Subjects.attachedCreature()),
                        new GrantTriggeredAbilityEffect(
                                new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                                UnlessPaysEffect.counterUnlessPays(1)),
                                Subjects.attachedCreature())))));
    }
}
