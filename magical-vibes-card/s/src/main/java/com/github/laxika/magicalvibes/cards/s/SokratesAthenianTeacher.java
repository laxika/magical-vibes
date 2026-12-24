package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ACR", collectorNumber = "67")
@CardRegistration(set = "ACR", collectorNumber = "121")
public class SokratesAthenianTeacher extends Card {

    public SokratesAthenianTeacher() {
        addStaticEffect(new ConditionalEffect(
                new SourceUntapped(),
                new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.source())));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        PreventDamageEffect.to(Subjects.eachPlayer()).from(new PermanentIsSourcePermanentPredicate()).combatOnly()
                            .andThen(PreventionRider.forEachRecipient(
                                    new DrawCardEffect(new Divided(new EventValue(), 2)),
                                    new DrawCardEffect(new Divided(new EventValue(), 2), Subjects.triggeringPlayer()))
                                    .countingUnpreventable())))),
                "Sokratic Dialogue — {T}: Until end of turn, target creature gains \"If this creature would deal combat damage to a player, prevent that damage. This creature's controller and that player each draw half that many cards, rounded down.\"",
                TargetFilters.creature()));
    }
}
