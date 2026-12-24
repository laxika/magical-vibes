package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.WrappedStackStaticEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "MIR", collectorNumber = "199")
public class TorrentOfLava extends Card {

    public TorrentOfLava() {
        addStaticEffect(new WrappedStackStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(true, null,
                        List.of(PreventDamageEffect.to(Subjects.source()).by(Subjects.granter()).preventingNext(1)),
                        "Tap: Prevent the next 1 damage that would be dealt to this creature by Torrent of Lava this turn."),
                Subjects.otherCreatures())));
        addSpellEffect(DealDamageEffect.toEachCreature(new XValue(),
                new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING))));
    }
}
