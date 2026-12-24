package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.cards.b.BattleScreech;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.cards.q.QuilledGreatwurm;
import com.github.laxika.magicalvibes.cards.d.DawnhandDissident;
import com.github.laxika.magicalvibes.cards.c.Conflagrate;
import com.github.laxika.magicalvibes.cards.d.DemonicEmbrace;
import com.github.laxika.magicalvibes.cards.d.DevilsPlay;
import com.github.laxika.magicalvibes.cards.d.DreadReturn;
import com.github.laxika.magicalvibes.cards.f.FalcoSparaPactweaver;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IntoThePit;
import com.github.laxika.magicalvibes.cards.n.NaturesRhythm;
import com.github.laxika.magicalvibes.cards.n.Nethergoyf;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.r.RadicalIdea;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.u.UnderworldBreach;
import com.github.laxika.magicalvibes.cards.u.UroTitanOfNaturesWrath;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A cast begun step by step asks for the objects the costs of the permission it is cast through take (CR 601.2b,
 * 601.2h), as it asks for those of the spell's own costs.
 */
@CardUsed({DawnhandDissident.class, QuilledGreatwurm.class, TreasureCruise.class, BattleScreech.class, Conflagrate.class, DemonicEmbrace.class, DevilsPlay.class, DreadReturn.class,
        FalcoSparaPactweaver.class, Forest.class, GrizzlyBears.class, IntoThePit.class, NaturesRhythm.class,
        Nethergoyf.class, Opt.class, Ornithopter.class, RadicalIdea.class, RavensCrime.class, Shock.class,
        SuntailHawk.class, UnderworldBreach.class, UroTitanOfNaturesWrath.class})
@DisplayName("A cast asks step by step for the costs of the permission it is cast through")
class PermissionCostStepsTest extends BaseCardTest {

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
    }

    private void beginFromGraveyard() {
        harness.beginCast(player1, PlayCardRequest.forCard(0).flashback(true).build());
    }

    private void beginFromLibraryTop() {
        harness.beginCast(player1, PlayCardRequest.builder().fromLibraryTop(true).build());
    }

    private List<Card> bears(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new GrizzlyBears());
        }
        return cards;
    }

    private List<Card> graveyardWith(Card cast, List<Card> others) {
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(cast);
        graveyard.addAll(others);
        harness.setGraveyard(player1, graveyard);
        return others;
    }

    private static List<UUID> ids(List<Card> cards) {
        return cards.stream().map(Card::getId).toList();
    }

    private void assertOnlyOnStack(Card spell) {
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(spell.getId()));
    }

    private int floating() {
        return gd.playerManaPools.get(player1.getId()).getTotal();
    }

    @Test
    @DisplayName("Escape asks which five other graveyard cards it exiles")
    void escapeAsksItsExiles() {
        Card uro = new UroTitanOfNaturesWrath();
        List<Card> others = graveyardWith(uro, bears(6));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        beginFromGraveyard();

        PendingInteraction.MultiGraveyardChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(asked.minCount()).isEqualTo(5);
        assertThat(asked.maxCount()).isEqualTo(5);
        assertThat(ids(asked.cards())).containsExactlyElementsOf(ids(others));

        harness.handleMultipleCardsChosen(player1, ids(others.subList(1, 6)));

        assertOnlyOnStack(uro);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(others.getFirst());
        assertThat(floating()).isZero();
    }

    @Test
    @DisplayName("An escape that can take only every other graveyard card exiles them unasked")
    void escapeWithExactlyEnoughCards() {
        Card uro = new UroTitanOfNaturesWrath();
        graveyardWith(uro, bears(5));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        beginFromGraveyard();

        assertOnlyOnStack(uro);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An escape without enough cards to exile changes nothing")
    void refusedEscapeChangesNothing() {
        graveyardWith(new UroTitanOfNaturesWrath(), bears(4));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.ensurePriority(player1);
        GameData short4 = gd.simulationCopy();

        assertThatThrownBy(this::beginFromGraveyard).isInstanceOf(IllegalStateException.class);
        assertThat(SimulationCopyProbe.difference(gd, short4, SimulationCopyCompletenessTest.EXCEPTIONS)).isNull();
    }

    @Test
    @DisplayName("An escape given up when asked for its exiles puts the card back and spends nothing")
    void givenUpEscapeIsReversed() {
        Card uro = new UroTitanOfNaturesWrath();
        List<Card> others = graveyardWith(uro, bears(6));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        beginFromGraveyard();
        gs.cancelCast(gd, player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).startsWith(uro).endsWith(others.toArray(Card[]::new));
        assertThat(floating()).isEqualTo(4);
        assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Retrace of a spell with a target asks its target, then which land it discards")
    void retraceAsksTargetThenLand() {
        Card crime = new RavensCrime();
        harness.setGraveyard(player1, List.of(crime));
        Card kept = new Forest();
        Card discarded = new Forest();
        harness.setHand(player1, List.of(new Opt(), kept, discarded));
        harness.addMana(player1, ManaColor.BLACK, 1);

        beginFromGraveyard();
        harness.handlePermanentChosen(player1, player2.getId());

        PendingInteraction.MultiGraveyardChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(ids(asked.cards())).containsExactly(kept.getId(), discarded.getId());
        harness.handleMultipleCardsChosen(player1, List.of(discarded.getId()));

        assertOnlyOnStack(crime);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2).contains(kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("Retrace without a land in hand can't be cast")
    void retraceWithoutLand() {
        harness.setGraveyard(player1, List.of(new RavensCrime()));
        harness.setHand(player1, List.of(new Opt()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> {
            beginFromGraveyard();
            harness.handlePermanentChosen(player1, player2.getId());
        }).isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Opt");
        assertThat(floating()).isOne();
    }

    @Test
    @DisplayName("Flashback that sacrifices three creatures asks its target, then which three")
    void flashbackAsksTargetThenSacrifices() {
        List<UUID> creatures = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            creatures.add(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId());
        }
        Card spell = new DreadReturn();
        Card target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(spell, target, new Ornithopter()));

        beginFromGraveyard();
        chooseGraveyardTarget(target);

        PendingInteraction.MultiPermanentChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(asked.validIds()).containsExactlyElementsOf(creatures);
        harness.handleMultiplePermanentsChosen(player1, creatures.subList(1, 4));

        assertOnlyOnStack(spell);
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getId)
                .containsExactly(creatures.getFirst());
    }

    private void chooseGraveyardTarget(Card target) {
        PendingInteraction asked = gd.interaction.activeInteraction();
        if (asked instanceof PendingInteraction.MultiGraveyardChoice) {
            harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        } else if (asked instanceof PendingInteraction.GraveyardChoice) {
            harness.handleGraveyardCardChosen(player1, gd.playerGraveyards.get(player1.getId()).indexOf(target));
        } else {
            harness.handlePermanentChosen(player1, target.getId());
        }
    }

    @Test
    @DisplayName("Jump-start asks which card it discards")
    void jumpStartAsksDiscard() {
        Card idea = new RadicalIdea();
        harness.setGraveyard(player1, List.of(idea));
        Card kept = new Opt();
        Card discarded = new Shock();
        harness.setHand(player1, List.of(kept, discarded));
        harness.addMana(player1, ManaColor.BLUE, 2);

        beginFromGraveyard();
        harness.handleMultipleCardsChosen(player1, List.of(discarded.getId()));

        assertOnlyOnStack(idea);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A card's own graveyard cast that discards asks its target, then which card, and pays its life")
    void graveyardCastAsksDiscard() {
        UUID bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        Card embrace = new DemonicEmbrace();
        harness.setGraveyard(player1, List.of(embrace));
        Card kept = new Opt();
        Card discarded = new Shock();
        harness.setHand(player1, List.of(kept, discarded));
        harness.addMana(player1, ManaColor.BLACK, 3);

        beginFromGraveyard();
        harness.handlePermanentChosen(player1, bear);
        harness.handleMultipleCardsChosen(player1, List.of(discarded.getId()));

        assertOnlyOnStack(embrace);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("Escape a permanent grants asks which three other graveyard cards it exiles")
    void grantedEscapeAsksItsExiles() {
        harness.addToBattlefield(player1, new UnderworldBreach());
        Card opt = new Opt();
        List<Card> others = graveyardWith(opt, bears(4));
        harness.addMana(player1, ManaColor.BLUE, 1);

        beginFromGraveyard();
        harness.handleMultipleCardsChosen(player1, ids(others.subList(0, 3)));

        assertOnlyOnStack(opt);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(others.get(3));
    }

    @Test
    @DisplayName("An escape that needs four card types takes only cards that have them")
    void escapeByCardTypes() {
        Card goyf = new Nethergoyf();
        Card thopter = new Ornithopter();
        Card land = new Forest();
        Card instant = new Opt();
        Card creature = new GrizzlyBears();
        graveyardWith(goyf, List.of(thopter, land, instant, creature));
        harness.addMana(player1, ManaColor.BLACK, 3);

        beginFromGraveyard();
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, ids(List.of(land, instant, creature))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, ids(List.of(thopter, land, instant)));

        assertOnlyOnStack(goyf);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(creature);
    }

    @Test
    @DisplayName("A flashback cost that discards X cards asks X, divides it, then asks which cards")
    void flashbackAsksXAndItsDiscards() {
        Card conflagrate = new Conflagrate();
        harness.setGraveyard(player1, List.of(conflagrate));
        List<Card> hand = List.of(new Opt(), new Shock(), new Forest());
        harness.setHand(player1, hand);
        harness.addMana(player1, ManaColor.RED, 2);

        beginFromGraveyard();
        PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(x.maxValue()).isEqualTo(3);
        harness.handleXValueChosen(player1, 2);
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
        harness.handleMultipleCardsChosen(player1, ids(hand.subList(0, 2)));

        assertOnlyOnStack(conflagrate);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(hand.get(2));
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("A flashback cost with {X} in its mana asks X")
    void flashbackAsksXOfItsMana() {
        Card play = new DevilsPlay();
        harness.setGraveyard(player1, List.of(play));
        harness.addMana(player1, ManaColor.RED, 5);

        beginFromGraveyard();
        PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(x.maxValue()).isEqualTo(2);
        harness.handleXValueChosen(player1, 2);
        harness.handlePermanentChosen(player1, player2.getId());

        assertOnlyOnStack(play);
        assertThat(floating()).isZero();
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Harmonize asks for up to one creature to tap, whose power reduces the cost")
    void harmonizeAsksItsCreature() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Ornithopter());
        Card rhythm = new NaturesRhythm();
        harness.setGraveyard(player1, List.of(rhythm));
        harness.addMana(player1, ManaColor.GREEN, 4);

        beginFromGraveyard();
        PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(x.maxValue()).isEqualTo(2);
        harness.handleXValueChosen(player1, 2);
        PendingInteraction.MultiPermanentChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(asked.validIds()).as("only a creature whose power leaves a payable cost").hasSize(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));

        assertOnlyOnStack(rhythm);
        assertThat(bear.isTapped()).isTrue();
        assertThat(floating()).isZero();
    }

    @Test
    @DisplayName("Flashback that taps three creatures asks which three")
    void flashbackAsksItsTaps() {
        List<Permanent> hawks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            hawks.add(harness.addToBattlefieldAndReturn(player1, new SuntailHawk()));
        }
        Card screech = new BattleScreech();
        harness.setGraveyard(player1, List.of(screech));

        beginFromGraveyard();
        harness.handleMultiplePermanentsChosen(player1, hawks.subList(1, 4).stream().map(Permanent::getId).toList());

        assertOnlyOnStack(screech);
        assertThat(hawks).extracting(Permanent::isTapped).containsExactly(false, true, true, true);
    }

    @Test
    @DisplayName("A library-top permission that sacrifices asks which permanent")
    void libraryTopAsksItsSacrifice() {
        Permanent pit = harness.addToBattlefieldAndReturn(player1, new IntoThePit());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Forest());
        Card opt = new Opt();
        harness.setLibrary(player1, List.of(opt, new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        beginFromLibraryTop();
        PendingInteraction.MultiPermanentChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(asked.validIds()).containsExactly(pit.getId(), bear.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));

        assertOnlyOnStack(opt);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Into the Pit");
    }

    @Test
    @DisplayName("A library-top permission that removes a counter asks which creature loses it")
    void libraryTopAsksItsCounter() {
        Permanent falco = harness.addToBattlefieldAndReturn(player1, new FalcoSparaPactweaver());
        falco.setCounterCount(CounterType.SHIELD, 1);
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Card opt = new Opt();
        harness.setLibrary(player1, List.of(opt, new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        beginFromLibraryTop();
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));

        assertOnlyOnStack(opt);
        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(falco.getCounterCount(CounterType.SHIELD)).isOne();
    }

    private Permanent bearWithCounters(int counters) {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, counters);
        return bear;
    }

    @Test
    @DisplayName("A graveyard cast that removes six counters asks for each in turn until only one creature has any left")
    void graveyardCastAsksEachCounter() {
        Permanent first = bearWithCounters(2);
        Permanent second = bearWithCounters(8);
        Card wurm = new QuilledGreatwurm();
        harness.setGraveyard(player1, List.of(wurm));
        harness.addMana(player1, ManaColor.GREEN, 6);

        beginFromGraveyard();
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(second.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));

        assertOnlyOnStack(wurm);
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("An exile permission that removes three counters asks which creature loses each")
    void exileCastAsksItsCounters() {
        Permanent dawnhand = harness.addToBattlefieldAndReturn(player1, new DawnhandDissident());
        Permanent first = bearWithCounters(3);
        Permanent second = bearWithCounters(3);
        Card exiled = new GrizzlyBears();
        gd.addToExile(player1.getId(), exiled, dawnhand.getId());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.beginCast(player1, PlayCardRequest.builder().fromExileCardId(exiled.getId()).build());
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(second.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(second.getId()));

        assertOnlyOnStack(exiled);
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();
    }

    @Test
    @DisplayName("Delve is offered only the cards an escape cost doesn't exile")
    void delveLeavesOutTheEscapeCards() {
        harness.addToBattlefield(player1, new UnderworldBreach());
        Card cruise = new TreasureCruise();
        List<Card> others = graveyardWith(cruise, bears(8));
        harness.addMana(player1, ManaColor.BLUE, 5);

        beginFromGraveyard();
        harness.handleMultipleCardsChosen(player1, ids(others.subList(0, 3)));
        PendingInteraction.MultiGraveyardChoice delve =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(ids(delve.cards())).containsExactlyElementsOf(ids(others.subList(3, 8)));
        assertThat(delve.minCount()).isEqualTo(3);
        harness.handleMultipleCardsChosen(player1, ids(others.subList(5, 8)));

        assertOnlyOnStack(cruise);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(others.get(3), others.get(4));
        assertThat(floating()).isZero();
    }
}
