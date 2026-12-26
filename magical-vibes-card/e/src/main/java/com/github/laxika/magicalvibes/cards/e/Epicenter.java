package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "ODY", collectorNumber = "192")
public class Epicenter extends Card {

    public Epicenter() {
        PermanentIsLandPredicate land = new PermanentIsLandPredicate();
        Condition threshold = Conditions.cardsInGraveyardAtLeast(7);

        // "Instead" picks one clause when the spell starts resolving. The threshold clause goes first: the
        // lands it sacrifices only add cards to the graveyard, so the non-threshold clause's check still
        // sees the threshold state from before any sacrifice.
        addSpellEffect(new ConditionalEffect(
                threshold,
                new SacrificeSelfEffect(Subjects.controlledBy(Subjects.eachPlayer(), land), Subjects.eachPlayer())));
        addSpellEffect(new ConditionalEffect(
                new NotCondition(threshold),
                new SacrificePermanentsEffect(1, land, Subjects.targetPlayer())));
    }
}
