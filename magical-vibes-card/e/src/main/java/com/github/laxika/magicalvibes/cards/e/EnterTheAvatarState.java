package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.Set;

@CardRegistration(set = "TLA", collectorNumber = "18")
public class EnterTheAvatarState extends Card {

    public EnterTheAvatarState() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                        GrantSubtypeEffect.adds(CardSubtype.AVATAR), Subjects.target()))
                .addSpellEffect(new GrantKeywordEffect(
                        Set.of(Keyword.FLYING, Keyword.FIRST_STRIKE, Keyword.LIFELINK, Keyword.HEXPROOF),
                        Subjects.target()));
    }
}
