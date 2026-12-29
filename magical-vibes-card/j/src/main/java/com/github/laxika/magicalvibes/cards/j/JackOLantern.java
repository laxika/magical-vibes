package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "254")
@CardRegistration(set = "DBL", collectorNumber = "254")
public class JackOLantern extends Card {

    public JackOLantern() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new SacrificeSelfCost(),
                        ExileCardsEffect.cards(
                                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                        new DrawCardEffect()
                ),
                "{1}, {T}, Sacrifice this artifact: Exile up to one target card from a graveyard. Draw a card."
        ));
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{1}",
                List.of(new ExileSelfFromGraveyardCost(), new AwardAnyColorManaEffect()),
                "{1}, Exile this card from your graveyard: Add one mana of any color."
        ));
    }
}
