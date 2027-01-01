package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

public class GuardChange extends Card {

    public GuardChange() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(new CreateTokenAttachedToTargetEffect(monsterRoleToken()));
    }

    private static CreateTokenEffect monsterRoleToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Monster", CardSubtype.AURA, CardSubtype.ROLE)
                .withAbilities(List.of(
                        StaticAbility.of(SequenceEffect.of(
                        new StaticBoostEffect(1, 1, Subjects.attachedCreature()),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.attachedCreature())))));
    }
}
