package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "455")
public class JudgmentOfAlexander extends Card {

    public JudgmentOfAlexander() {
        PermanentPredicate yourCommanderCreatures = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentIsCommanderPredicate()));
        addSpellEffect(PreventDamageEffect.toYou().fromSourcesOpponentsControl()
                .andThen(PreventionRider.forEachSource(new QueueReflexiveAbilityEffect(
                                DealDamageEffect.to(Subjects.triggering(), new SourcePower())
                                        .dealtBy(Subjects.controlledBy(Subjects.you(), yourCommanderCreatures))))
                        .ifFrom(new PermanentIsCreaturePredicate())));
    }
}
