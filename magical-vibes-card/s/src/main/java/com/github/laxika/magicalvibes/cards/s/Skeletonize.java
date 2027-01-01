package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ResolveEffectOnTargetDeathThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ALA", collectorNumber = "114")
@CardRegistration(set = "A25", collectorNumber = "149")
public class Skeletonize extends Card {

    public Skeletonize() {
        // 1/1 black Skeleton token with "{B}: Regenerate this token."
        CreateTokenEffect skeletonToken =
                CreateTokenEffect.creature("Skeleton", 1, 1, CardColor.BLACK, CardSubtype.SKELETON)
                        .withActivatedAbilities(List.of(new ActivatedAbility(false, "{B}", List.of(new RegenerateEffect()), "{B}: Regenerate this token.")));

        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(3))
                .addSpellEffect(ResolveEffectOnTargetDeathThisTurnEffect.ifDealtDamageThisWay(skeletonToken));
    }
}
