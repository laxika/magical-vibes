package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "180")
public class LysAlanaDignitary extends Card {

    public LysAlanaDignitary() {
        addCastingCost(BeholdCost.orPayMana(CardSubtype.ELF, "{2}"));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.GREEN, 2)),
                "{T}: Add {G}{G}. Activate only if there is an Elf card in your graveyard.")
                .withRequiredGraveyardCards(new CardSubtypePredicate(CardSubtype.ELF), 1, "an Elf card in your graveyard"));
    }
}
