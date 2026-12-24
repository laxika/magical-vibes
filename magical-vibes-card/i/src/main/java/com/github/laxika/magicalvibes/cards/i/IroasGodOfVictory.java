package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.DevotionToColorsAtLeast;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;

import java.util.Set;

@CardRegistration(set = "JOU", collectorNumber = "150")
@CardRegistration(set = "SLD", collectorNumber = "70")
@CardRegistration(set = "SLD", collectorNumber = "2215")
@CardRegistration(set = "PIO", collectorNumber = "309")
@CardRegistration(set = "C16", collectorNumber = "205")
public class IroasGodOfVictory extends Card {

    public IroasGodOfVictory() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(new DevotionToColorsAtLeast(
                        Set.of(ManaColor.RED, ManaColor.WHITE), 7)),
                new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source())));
        addStaticEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.creaturesYouControl()));
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.narrowed(Subjects.creaturesYouControl(),
                new PermanentIsAttackingPredicate())));
    }
}
