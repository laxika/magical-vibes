package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AllowCastSourceCardFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "1")
public class EmrakulTheExigentDoom extends Card {

    public EmrakulTheExigentDoom() {
        // When you cast this spell, untap all lands you control.
        addTrigger(Triggers.youCastThisSpell(),
                new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate())));

        // Ward—Sacrifice three permanents.
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessSacrifices(3, new PermanentTruePredicate(), "permanents"));

        // {3}, Exile this card from your hand: Target land gains "{T}: Add {C}{C}" until this card is
        // cast from exile. You may cast this card for as long as it remains exiled.
        ActivatedAbility landManaAbility = new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.COLORLESS, 2)),
                "{T}: Add {C}{C}."
        );
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{3}",
                List.of(new GrantActivatedAbilityEffect(
                                landManaAbility,
                                Subjects.target(),
                                null,
                                Duration.UNTIL_SOURCE_CARD_CAST_FROM_EXILE
                        ),
                        // "You may cast this card for as long as it remains exiled" only if the ability resolves.
                        AllowCastSourceCardFromExileEffect.whileExiled()),
                "{3}, Exile this card from your hand: Target land gains \"{T}: Add {C}{C}\" until this card is cast from exile. You may cast this card for as long as it remains exiled.",
                TargetFilters.land()
        ).withExilesSourceFromHand());
    }
}
