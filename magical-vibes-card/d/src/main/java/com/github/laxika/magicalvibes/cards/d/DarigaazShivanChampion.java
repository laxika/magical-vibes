package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceCardInExile;
import com.github.laxika.magicalvibes.model.condition.SourceCardInExileWithCounter;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect.SpellbookCard;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersFromExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDMU", collectorNumber = "22")
public class DarigaazShivanChampion extends Card {

    /**
     * Shivan Dragon, Moonveil Regent, Terror of the Peaks, Leyline Tyrant, Immersturm Predator, Manaform Hellkite,
     * Bone Dragon, Demanding Dragon, Skarrgan Hellkite, Thunderbreak Regent, Black Dragon, Skyship Stalker and Red
     * Dragon, each by a printing of a core set or an expansion.
     */
    private static final List<SpellbookCard> SPELLBOOK = List.of(
            new SpellbookCard("10E", "230"),
            new SpellbookCard("MID", "149"),
            new SpellbookCard("M21", "164"),
            new SpellbookCard("ZNR", "147"),
            new SpellbookCard("KHM", "214"),
            new SpellbookCard("VOW", "170"),
            new SpellbookCard("M19", "88"),
            new SpellbookCard("M19", "135"),
            new SpellbookCard("RNA", "114"),
            new SpellbookCard("DTK", "162"),
            new SpellbookCard("AFR", "90"),
            new SpellbookCard("KLD", "130"),
            new SpellbookCard("AFR", "160"));

    public DarigaazShivanChampion() {
        // It gains "At the beginning of your upkeep, if this card is exiled, remove an egg counter from it. Then if it
        // has no egg counters on it, put it onto the battlefield."
        TriggeredAbility hatch = new TriggeredAbility(
                List.of(new TriggerCondition(Triggers.upkeep(ActivePlayer.YOU), AbilityZones.EXILE)),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceCardInExile()),
                List.of(new EffectRegistration(SequenceEffect.of(
                        new RemoveCountersFromExiledCardsEffect(Subjects.sourceCard(), CounterType.EGG),
                        new ConditionalEffect(new NotCondition(new SourceCardInExileWithCounter(CounterType.EGG)),
                                new PutCardsOntoBattlefieldEffect(Subjects.sourceCard()))))));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                ConjureCardsEffect.atRandomFrom(SPELLBOOK, ConjureDestination.intoExileFaceDown())
                        .withAbilities(List.of(hatch)),
                new PutCounterOnExiledCardsEffect(Subjects.cardsThisWay(StepKind.CONJURE), CounterType.EGG, 3));
    }
}
