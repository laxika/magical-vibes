package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;


@CardRegistration(set = "DFT", collectorNumber = "207")
public class HauntTheNetwork extends Card {

    public HauntTheNetwork() {
        DeterminedOnce artifactsYouControl = new DeterminedOnce(new PermanentCount(
                new PermanentIsArtifactPredicate(), CountScope.CONTROLLER));

        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        ))
                .addSpellEffect(CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER).withAmount(2)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING))
                .addSpellEffect(new LoseLifeEffect(artifactsYouControl, Subjects.targetPlayer()))
                .addSpellEffect(new GainLifeEffect(artifactsYouControl));
    }
}
