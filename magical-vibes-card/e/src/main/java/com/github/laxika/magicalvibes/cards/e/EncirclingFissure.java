package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BFZ", collectorNumber = "23")
public class EncirclingFissure extends Card {

    @Override
    public int getMinTargetsWhenCastForAlternateCost() {
        return 2;
    }

    public EncirclingFissure() {
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{4}{W}"))));

        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"))
                .addSpellEffect(PreventDamageEffect.dealtBy(new PermanentIsCreaturePredicate()).fromSourcesControlledBy(Subjects.targetPlayer()).combatOnly());

        target(TargetFilters.landYouControl(), 0, 1)
                .addSpellEffect(new ConditionalEffect(
                        new CastForAlternateCost(),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2)))
                .addSpellEffect(new ConditionalEffect(
                        new CastForAlternateCost(),
                        new AnimatePermanentsEffect(
                                0, 0, List.of(CardSubtype.ELEMENTAL), Set.of(Keyword.HASTE), null,
                                Set.of(CardType.CREATURE), Subjects.target(), Duration.PERMANENT)));
    }
}
