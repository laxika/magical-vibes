package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SetCardTypesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerChoosesOneEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WHO", collectorNumber = "46")
@CardRegistration(set = "WHO", collectorNumber = "361")
@CardRegistration(set = "WHO", collectorNumber = "651")
public class HuntedByTheFamily extends Card {

    public static final String HUMAN_OPTION =
            "That creature becomes a 1/1 white Human creature and loses all abilities";
    public static final String COPY_OPTION = "You create a token that's a copy of it";

    public HuntedByTheFamily() {
        // For each target in turn its controller faces the choice, the chosen option performed before the next one;
        // "that creature" is the target bound for that repetition, which facing the choice leaves alone.
        target(TargetFilters.creatureAnOpponentControls(), 0, 4)
                .addSpellEffect(RepeatEffect.forEachTarget(TargetPlayerChoosesOneEffect.villainousChoiceFacedBy(
                        Subjects.controllerOf(Subjects.target()), List.of(
                                new ChooseOneEffect.ChooseOneOption(HUMAN_OPTION, SequenceEffect.of(
                                        new SetCardTypesEffect(Set.of(CardType.CREATURE), Subjects.target(),
                                                Duration.PERMANENT),
                                        BecomeColorsEffect.of(CardColor.WHITE, Subjects.target(), Duration.PERMANENT),
                                        new GrantStaticEffectToPermanentsEffect(
                                                GrantSubtypeEffect.becomes(CardSubtype.HUMAN), Subjects.target()),
                                        new SetBasePowerToughnessEffect(1, 1, Subjects.target(), Duration.PERMANENT),
                                        new LosesAllAbilitiesEffect(Subjects.target(), Duration.PERMANENT))),
                                new ChooseOneEffect.ChooseOneOption(COPY_OPTION,
                                        CreateTokenCopyOfTargetPermanentEffect.ofTarget())))));
    }
}
