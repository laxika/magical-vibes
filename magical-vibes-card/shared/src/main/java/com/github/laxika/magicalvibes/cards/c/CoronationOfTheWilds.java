package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

public class CoronationOfTheWilds extends Card {

    /* The MB2 playtest printing is absent from the public oracle feeds. */
    static {
        Card.registerOracle("CoronationOfTheWilds", new OracleData(
                "Coronation of the Wilds",
                CardType.SORCERY,
                Set.of(),
                "{2}{G}",
                CardColor.GREEN,
                List.of(CardColor.GREEN),
                List.of(CardColor.GREEN),
                Set.of(),
                List.of(),
                "Target creature you control becomes a legendary Noble in addition to its other types and gains "
                        + "\"{T}: Add one mana of any color.\"\nDraw a card.",
                null,
                null,
                Set.of(),
                null,
                null,
                null));
    }

    public CoronationOfTheWilds() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(new GrantStaticEffectToPermanentsEffect(
                        GrantSupertypeEffect.adds(CardSupertype.LEGENDARY), Subjects.target()))
                .addSpellEffect(new GrantStaticEffectToPermanentsEffect(
                        GrantSubtypeEffect.adds(CardSubtype.NOBLE), Subjects.target()))
                .addSpellEffect(new GrantActivatedAbilityEffect(
                        ManaAbilities.tapForAnyColor(), Subjects.target(), null, Duration.PERMANENT))
                .addSpellEffect(new DrawCardEffect(1));
    }
}
