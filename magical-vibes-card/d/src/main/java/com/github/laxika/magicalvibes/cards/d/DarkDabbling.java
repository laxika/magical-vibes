package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ORI", collectorNumber = "89")
@CardRegistration(set = "UMA", collectorNumber = "91")
public class DarkDabbling extends Card {

    public DarkDabbling() {
        // Regenerate target creature. Draw a card.
        target(TargetFilters.creature());
        addSpellEffect(new RegenerateEffect(true));
        addSpellEffect(new DrawCardEffect(1));

        // Spell mastery — If there are two or more instant and/or sorcery cards in your graveyard,
        // also regenerate each other creature you control.
        addSpellEffect(new ConditionalEffect(new GraveyardCardThreshold(2, new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)
        ))), RegenerateEffect.each(
                Subjects.except(Subjects.creaturesYouControl(), Subjects.targetDeclaredElsewhere()))));
    }
}
