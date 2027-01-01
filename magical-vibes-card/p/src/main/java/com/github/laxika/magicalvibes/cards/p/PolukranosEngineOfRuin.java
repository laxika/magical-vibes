package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class PolukranosEngineOfRuin extends Card {

    private static final CreateTokenEffect REACH_HYDRA =
            CreateTokenEffect.creature("Phyrexian Hydra", 3, 3, List.of(CardColor.GREEN, CardColor.WHITE),
                    CardSubtype.PHYREXIAN, CardSubtype.HYDRA)
                    .withKeywords(Keyword.REACH);
    private static final CreateTokenEffect LIFELINK_HYDRA =
            CreateTokenEffect.creature("Phyrexian Hydra", 3, 3, List.of(CardColor.GREEN, CardColor.WHITE),
                    CardSubtype.PHYREXIAN, CardSubtype.HYDRA)
                    .withKeywords(Keyword.LIFELINK);
    private static final CreateTokenEffect CREATE_HYDRAS =
            REACH_HYDRA.withSimultaneousTokens(List.of(LIFELINK_HYDRA));

    public PolukranosEngineOfRuin() {
        addTrigger(Triggers.dies(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentHasSubtypePredicate(CardSubtype.HYDRA),
                                new PermanentNotPredicate(new PermanentIsTokenPredicate()))),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                CREATE_HYDRAS);
    }
}
