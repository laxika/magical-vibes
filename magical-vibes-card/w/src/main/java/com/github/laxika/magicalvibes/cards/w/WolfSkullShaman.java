package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.CardsInLibraryAtLeast;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryMatchesPredicate;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MOR", collectorNumber = "140")
public class WolfSkullShaman extends Card {

    public WolfSkullShaman() {
        // Kinship — At the beginning of your upkeep, you may look at the top card of your library.
        // If it shares a creature type with this creature, you may reveal it. If you do, create a
        // 2/2 green Wolf creature token.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new ConditionalEffect(new CardsInLibraryAtLeast(1), new MayEffect(SequenceEffect.of(
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.you()),
                        new ConditionalEffect(
                                new TopCardOfLibraryMatchesPredicate(new CardSharesCreatureTypeWithSourcePredicate()),
                                new MayEffect(new RevealTopCardOfLibraryEffect(Subjects.you()),
                                        "Reveal the top card of your library?"))),
                        "Look at the top card of your library?")),
                new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL),
                        new CreateTokenEffect("Wolf", 2, 2, CardColor.GREEN,
                                List.of(CardSubtype.WOLF), Set.of(), Set.of())));
    }
}
