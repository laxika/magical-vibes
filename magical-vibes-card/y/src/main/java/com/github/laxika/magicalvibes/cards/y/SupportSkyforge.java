package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantCardCharacteristicsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YDFT", collectorNumber = "26")
public class SupportSkyforge extends Card {

    private static final List<DraftFromSpellbookEffect.SpellbookCard> SPELLBOOK = List.of(
            new DraftFromSpellbookEffect.SpellbookCard("AER", "153"),
            new DraftFromSpellbookEffect.SpellbookCard("NEO", "247"),
            new DraftFromSpellbookEffect.SpellbookCard("KLD", "233"),
            new DraftFromSpellbookEffect.SpellbookCard("KLD", "235"),
            new DraftFromSpellbookEffect.SpellbookCard("AER", "142"),
            new DraftFromSpellbookEffect.SpellbookCard("DFT", "1"),
            new DraftFromSpellbookEffect.SpellbookCard("DFT", "47"),
            new DraftFromSpellbookEffect.SpellbookCard("KLD", "234"));

    public SupportSkyforge() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO).withAmount(4)
                        .withTypes(CardType.ARTIFACT));
        // "Becomes an artifact creature" keeps the card's other types (CR 205.1b).
        addTrigger(Triggers.attacks(),
                new DraftCardFromSpellbookEffect(SPELLBOOK),
                new PerpetuallyGrantCardCharacteristicsEffect(Set.of(CardType.ARTIFACT, CardType.CREATURE), Set.of(),
                        List.of()).to(Subjects.cardsThisWay(StepKind.CONJURE)));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new CrewCost(4), AnimatePermanentsEffect.crew()),
                "Crew 4"
        ));
    }
}
