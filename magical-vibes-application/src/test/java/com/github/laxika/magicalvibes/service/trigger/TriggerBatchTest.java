package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.cards.a.AltarsReap;
import com.github.laxika.magicalvibes.cards.e.EladamrisVineyard;
import com.github.laxika.magicalvibes.cards.e.ElvishChampion;
import com.github.laxika.magicalvibes.cards.e.ElvishVisionary;
import com.github.laxika.magicalvibes.cards.f.Ferocification;
import com.github.laxika.magicalvibes.cards.g.GetThePoint;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HistoriansBoon;
import com.github.laxika.magicalvibes.cards.h.HistoryOfBenalia;
import com.github.laxika.magicalvibes.cards.i.InfernoTitan;
import com.github.laxika.magicalvibes.cards.k.KnightRampager;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MyrRetriever;
import com.github.laxika.magicalvibes.cards.n.NiblisOfFrost;
import com.github.laxika.magicalvibes.cards.p.PerilousMyr;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StrictProctor;
import com.github.laxika.magicalvibes.cards.t.TarPitWarrior;
import com.github.laxika.magicalvibes.cards.t.TriumphOfGerrard;
import com.github.laxika.magicalvibes.cards.v.VenserShaperSavant;
import com.github.laxika.magicalvibes.cards.w.WaterfallAerialist;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Triggered abilities go on the stack in batches (CR 603.3b)")
@CardUsed({PerilousMyr.class, TarPitWarrior.class, Pyroclasm.class, MyrRetriever.class, WaterfallAerialist.class,
        ElvishChampion.class, NiblisOfFrost.class, LlanowarElves.class, AltarsReap.class, InfernoTitan.class,
        Ferocification.class, Shock.class, VenserShaperSavant.class, HistoriansBoon.class, HistoryOfBenalia.class, TriumphOfGerrard.class,
        EladamrisVineyard.class, StrictProctor.class, ElvishVisionary.class, KnightRampager.class, GetThePoint.class,
        GrizzlyBears.class})
class TriggerBatchTest extends BaseCardTest {

    private Permanent sturdy(Player player, Card creature) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, creature);
        permanent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        return permanent;
    }

    private void mainPhaseOf(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    private void pyroclasm(Player caster) {
        mainPhaseOf(caster);
        harness.setHand(caster, List.of(new Pyroclasm()));
        harness.addMana(caster, ManaColor.RED, 2);
        harness.castSorcery(caster, 0);
        harness.passBothPriorities();
    }

    private UUID askedPlayer() {
        return gd.interaction.activeInteraction().decidingPlayerId();
    }

    /** The names of the objects on the stack, the one that resolves first last. */
    private List<String> stack() {
        return gd.stack.stream().map(entry -> entry.getCard().getName()).toList();
    }

    @Test
    @DisplayName("An ability that triggers on being targeted goes above the nonactive player's ability that targets it")
    void becomesTargetGoesAboveTheAbilityThatTargets() {
        harness.addToBattlefield(player2, new PerilousMyr());
        Permanent warrior = sturdy(player1, new TarPitWarrior());

        pyroclasm(player1);
        harness.handlePermanentChosen(player2, warrior.getId());

        assertThat(stack()).containsExactly("Perilous Myr", "Tar Pit Warrior");
    }

    @Test
    @DisplayName("What triggers while a batch is put on the stack goes above all of it")
    void becomesTargetGoesAboveTheWholeBatch() {
        harness.addToBattlefield(player1, new PerilousMyr());
        harness.addToBattlefield(player1, new PerilousMyr());
        Permanent warrior = sturdy(player1, new TarPitWarrior());

        pyroclasm(player1);
        harness.handlePermanentChosen(player1, warrior.getId());
        harness.handlePermanentChosen(player1, player2.getId());

        if (gd.interaction.isAwaitingInput()) {
            harness.handleListChoice(player1, gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)
                    .choices().getFirst().key());
        }
        assertThat(stack()).containsExactly("Perilous Myr", "Perilous Myr", "Tar Pit Warrior");
    }

    @Test
    @DisplayName("Ward on the active player's creature counters the nonactive player's ability that targets it")
    void wardOfTheActivePlayerCountersTheAbility() {
        harness.addToBattlefield(player2, new PerilousMyr());
        Permanent aerialist = sturdy(player1, new WaterfallAerialist());

        pyroclasm(player1);
        int damageBefore = aerialist.getMarkedDamage();
        harness.handlePermanentChosen(player2, aerialist.getId());
        assertThat(stack()).containsExactly("Perilous Myr", "Waterfall Aerialist");
        harness.passBothPriorities();

        assertThat(stack()).isEmpty();
        assertThat(aerialist.getMarkedDamage()).isEqualTo(damageBefore);
    }

    @Test
    @DisplayName("Ward triggers for each of several creatures one ability targets, all above it")
    void wardOnSeveralTargetsOfOneAbility() {
        Permanent first = sturdy(player1, new WaterfallAerialist());
        Permanent second = sturdy(player1, new WaterfallAerialist());
        mainPhaseOf(player2);
        gd.playersAutoOrderingTriggers.add(player1.getId());
        harness.declareDivision(Map.of(first.getId(), 1, second.getId(), 2));
        harness.setHand(player2, List.of(new InfernoTitan()));
        harness.addMana(player2, ManaColor.RED, 6);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(stack()).containsExactly("Inferno Titan", "Waterfall Aerialist", "Waterfall Aerialist");
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(stack()).isEmpty();
        assertThat(first.getMarkedDamage() + second.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The target of a chosen mode becomes a target as the ability goes on the stack (CR 603.3c)")
    void targetOfAChosenModeTriggers() {
        harness.addToBattlefield(player1, new Ferocification());
        Permanent warrior = sturdy(player1, new TarPitWarrior());
        mainPhaseOf(player1);

        harness.passBothPriorities();
        harness.handleListChoice(player1, "Target creature you control gets +2/+0 until end of turn");
        harness.handlePermanentChosen(player1, warrior.getId());

        assertThat(stack()).containsExactly("Ferocification", "Tar Pit Warrior");
    }

    @Test
    @DisplayName("A spell's targets trigger above it once it is cast (CR 601.2i)")
    void targetsOfASpellTriggerAboveIt() {
        Permanent aerialist = sturdy(player2, new WaterfallAerialist());
        mainPhaseOf(player1);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, aerialist.getId());

        assertThat(stack()).containsExactly("Shock", "Waterfall Aerialist");
        harness.passBothPriorities();
        assertThat(stack()).isEmpty();
        assertThat(aerialist.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The active player chooses targets first, whichever ability triggered first")
    void activePlayerChoosesFirst() {
        harness.addToBattlefield(player1, new PerilousMyr());
        harness.addToBattlefield(player2, new PerilousMyr());

        pyroclasm(player2);

        assertThat(askedPlayer()).isEqualTo(player2.getId());
        harness.handlePermanentChosen(player2, player1.getId());
        assertThat(askedPlayer()).isEqualTo(player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.stack).extracting(entry -> entry.getControllerId())
                .containsExactly(player2.getId(), player1.getId());
    }

    @Test
    @DisplayName("The active player chooses first also when the choices are of different kinds")
    void activePlayerChoosesFirstAcrossKindsOfChoice() {
        harness.addToBattlefield(player2, new PerilousMyr());
        harness.addToBattlefield(player1, new MyrRetriever());
        harness.setGraveyard(player1, List.of(new PerilousMyr()));

        pyroclasm(player1);

        assertThat(askedPlayer()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The active player chooses target cards in graveyards first, whichever ability triggered first")
    void activePlayerChoosesGraveyardCardsFirst() {
        harness.addToBattlefield(player1, new MyrRetriever());
        harness.addToBattlefield(player2, new MyrRetriever());
        PerilousMyr mine = new PerilousMyr();
        PerilousMyr theirs = new PerilousMyr();
        harness.setGraveyard(player1, List.of(mine));
        harness.setGraveyard(player2, List.of(theirs));

        pyroclasm(player2);

        assertThat(askedPlayer()).isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(theirs.getId()));
        assertThat(askedPlayer()).isEqualTo(player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(mine.getId()));
        assertThat(gd.stack).extracting(entry -> entry.getControllerId())
                .containsExactly(player2.getId(), player1.getId());
    }

    @Test
    @DisplayName("A creature with lethal damage dies before the target of an ability a cast triggered is chosen (CR 704.3)")
    void stateBasedActionsComeBeforeTheFirstChoice() {
        Permanent champion = harness.addToBattlefieldAndReturn(player1, new ElvishChampion());
        harness.addToBattlefield(player1, new NiblisOfFrost());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        sturdy(player2, new TarPitWarrior());
        elves.setMarkedDamage(1);
        mainPhaseOf(player1);
        harness.setHand(player1, List.of(new AltarsReap()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castInstantWithSacrifice(player1, 0, null, champion.getId());

        harness.assertInGraveyard(player2, "Llanowar Elves");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .doesNotContain(elves.getId());
    }

    @Test
    @DisplayName("The legend rule is applied before the target of the entering legend's ability is chosen (CR 704.3)")
    void legendRuleComesBeforeTheTarget() {
        Permanent old = harness.addToBattlefieldAndReturn(player1, new VenserShaperSavant());
        mainPhaseOf(player1);
        harness.setHand(player1, List.of(new VenserShaperSavant()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.permanentChoiceContext()).isNotInstanceOf(PermanentChoiceContext.TriggerTargetChoice.class);
        Permanent entered = gd.playerBattlefields.get(player1.getId()).getLast();
        harness.handlePermanentChosen(player1, entered.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(entered.getId()).doesNotContain(old.getId());
    }

    /** Brings {@code player}'s turn to its precombat main phase, where {@code saga} gets its last lore counter. */
    private void finalChapterOf(Player player, Card saga) {
        harness.addToBattlefieldAndReturn(player, saga).setCounterCount(CounterType.LORE, 2);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("An ability that triggers on a final chapter triggering goes above it with nothing to order")
    void triggerOnAnAbilityTriggeringGoesAboveThatAbility() {
        harness.addToBattlefield(player1, new HistoriansBoon());
        harness.setAutoOrderTriggers(player1, false);

        finalChapterOf(player1, new HistoryOfBenalia());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(stack()).containsExactly("History of Benalia", "Historian's Boon");
    }

    @Test
    @DisplayName("The abilities that trigger on an ability triggering go above every player's others")
    void triggerOnAnAbilityTriggeringGoesAboveTheOpponentsAbilities() {
        harness.addToBattlefield(player1, new HistoriansBoon());
        harness.addToBattlefield(player2, new EladamrisVineyard());

        finalChapterOf(player1, new HistoryOfBenalia());

        assertThat(stack()).containsExactly("History of Benalia", "Eladamri's Vineyard", "Historian's Boon");
    }

    @Test
    @DisplayName("The abilities that trigger on an ability triggering wait for that ability's target")
    void triggerOnAnAbilityTriggeringWaitsForTheTargetsOfTheOthers() {
        harness.addToBattlefield(player1, new HistoriansBoon());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        finalChapterOf(player1, new TriumphOfGerrard());
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(stack()).containsExactly("Triumph of Gerrard", "Historian's Boon");
    }

    @Test
    @DisplayName("The active player's Strict Proctor taxes the nonactive player's ability from above it")
    void activePlayersTriggerOnTheNonactivePlayersAbility() {
        harness.addToBattlefield(player1, new StrictProctor());
        mainPhaseOf(player1);

        harness.enterBattlefieldAndReturn(player2, new ElvishVisionary());
        harness.beginTriggerChoices();

        assertThat(stack()).containsExactly("Elvish Visionary", "Strict Proctor");
    }

    @Test
    @DisplayName("A copied game picks a random target without touching the game it was copied from")
    void randomTargetOfACopiedGameLeavesTheGameAlone() {
        Permanent knight = harness.addToBattlefieldAndReturn(player2, new KnightRampager());
        mainPhaseOf(player1);
        harness.setHand(player1, List.of(new GetThePoint()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player1, 0, knight.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNotNull();
        var waiting = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(waiting.triggerRecord().isParkedAtStackDoor()).isTrue();

        GameData copy = gd.simulationCopy();
        copy.interaction.clearAwaitingInput();
        copy.pendingEffectResolutionEntry = null;
        copy.resolvingEntry = null;
        GameTestEngineContext.get().getBean(GameMutationCoordinator.class).mutate(copy, () ->
                GameTestEngineContext.get().getBean(TriggerChoiceService.class).askNext(copy));

        assertThat(copy.stack).extracting(entry -> entry.getCard().getName())
                .containsExactly("Get the Point", "Knight Rampager");
        assertThat(copy.stack.getLast()).isNotSameAs(waiting.triggerRecord());
        assertThat(waiting.triggerRecord().isParkedAtStackDoor()).isTrue();
        assertThat(waiting.triggerRecord().getTargetId()).isNull();
        assertThat(stack()).containsExactly("Get the Point");
    }
}
