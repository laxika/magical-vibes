package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.SourceIsEnchantment;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "USG", collectorNumber = "110")
@CardRegistration(set = "DMR", collectorNumber = "72")
public class VeiledSerpent extends Card {

    public VeiledSerpent() {
        addCycling("{2}");
        // The intervening "if" is rechecked before each effect, so the grant comes first: once the
        // Serpent becomes a creature it is no longer an enchantment.
        addTrigger(Triggers.opponentCastsSpell().anySpell(),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceIsEnchantment()),
                new GrantStaticEffectToSourceEffect(new GrantEffectEffect(
                        CantAttackOrBlockUnlessEffect.attack(
                                Conditions.defendingPlayer(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.ISLAND))),
                                "an Island"),
                        Subjects.source())),
                AnimatePermanentsEffect.sourceBecomesCreature(4, 4, List.of(CardSubtype.SERPENT), Set.of()));
    }
}
