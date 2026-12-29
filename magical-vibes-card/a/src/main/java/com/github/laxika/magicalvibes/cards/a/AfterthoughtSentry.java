package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "166")
public class AfterthoughtSentry extends Card {

    public AfterthoughtSentry() {
        // {2}: This creature gains flying until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(new GrantKeywordEffect(Keyword.FLYING, Subjects.source())),
                "{2}: This creature gains flying until end of turn."));

        // Whenever this creature attacks, exile up to one target card from a graveyard.
        addTrigger(Triggers.attacks(), ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 1)));
    }
}
