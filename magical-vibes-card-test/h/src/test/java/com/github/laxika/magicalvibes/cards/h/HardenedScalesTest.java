package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.a.AbzanAdvantage;
import com.github.laxika.magicalvibes.cards.m.MerfolkBranchwalker;
import com.github.laxika.magicalvibes.cards.r.RenegadeKrasis;
import com.github.laxika.magicalvibes.cards.n.NessianAsp;
import com.github.laxika.magicalvibes.cards.g.GrumgullyTheGenerous;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.g.GorgerWurm;
import com.github.laxika.magicalvibes.cards.m.MimeoplasmReveredOne;
import com.github.laxika.magicalvibes.cards.p.Pentavus;
import com.github.laxika.magicalvibes.cards.p.PhoenixChick;
import com.github.laxika.magicalvibes.cards.s.ShimatsuTheBloodcloaked;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SparkDouble;
import com.github.laxika.magicalvibes.cards.s.StranglerootGeist;
import com.github.laxika.magicalvibes.cards.t.TenaciousPup;
import com.github.laxika.magicalvibes.cards.t.TimberlandGuide;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.EvolveEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HardenedScales.class, GrizzlyBears.class, TimberlandGuide.class, Pentavus.class,
        CorpsejackMenace.class, StranglerootGeist.class, Shock.class, TenaciousPup.class, GrumgullyTheGenerous.class,
        GorgerWurm.class, SparkDouble.class, ShimatsuTheBloodcloaked.class, MimeoplasmReveredOne.class,
        PhoenixChick.class,
        NessianAsp.class,
        RenegadeKrasis.class,
        HillGiant.class,
        MerfolkBranchwalker.class,
        AbzanAdvantage.class})
class HardenedScalesTest extends BaseCardTest {

    @Test
    @DisplayName("adds one +1/+1 counter to counters put on a creature you control")
    void addsOneCounterOnControlledCreature() {
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new TimberlandGuide()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("does not add a counter to a creature an opponent controls")
    void doesNotAddOnOpponentCreature() {
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new TimberlandGuide()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("multiple Hardened Scales add one counter each")
    void multipleScalesStack() {
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new TimberlandGuide()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("adds one counter to a creature entering with +1/+1 counters")
    void addsOneToEnterWithCounters() {
        harness.addToBattlefield(player1, new HardenedScales());

        harness.setHand(player1, List.of(new Pentavus()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent pentavus = findPermanent(player1, "Pentavus");
        assertThat(pentavus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
    }

    @Test
    @DisplayName("adds one counter to a creature entering with +1/+1 counters from two sources")
    void addsOneToEnterWithCountersFromTwoSources() {
        harness.addToBattlefield(player1, new HardenedScales());
        castPentavusAfterTenaciousPupBoon();
        harness.passBothPriorities();

        Permanent pentavus = findPermanent(player1, "Pentavus");
        assertThat(pentavus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);
    }

    @Test
    @DisplayName("applying Hardened Scales before the doubler to counters from two sources gives fourteen counters")
    void scalesThenDoublerOnCountersFromTwoSources() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        castPentavusAfterTenaciousPupBoon();
        harness.passBothPriorities();
        chooseReplacement("Hardened Scales");

        assertThat(findPermanent(player1, "Pentavus").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(14);
    }

    @Test
    @DisplayName("adds a counter separately for each counter placement event")
    void addsOneForEachSeparateEvent() {
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new TimberlandGuide(), new TimberlandGuide()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("does not modify an opponent's creature entering with counters")
    void doesNotModifyOpponentEnteringCreature() {
        harness.addToBattlefield(player2, new HardenedScales());
        harness.setHand(player1, List.of(new Pentavus()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Pentavus").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(5);
    }

    @Test
    @DisplayName("applies when an opponent puts counters on your creature")
    void appliesToCountersPlacedByOpponent() {
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new TimberlandGuide()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("offers the affected creature's controller a choice of replacement order")
    void controllerChoosesOrderWithCounterDoubler() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.setHand(player1, List.of(new Pentavus()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(findPermanents(player1, "Pentavus")).isEmpty();
    }

    @Test
    @DisplayName("applying Hardened Scales before the doubler makes the creature enter with twelve counters")
    void scalesThenDoublerEntersWithTwelve() {
        castPentavusWithScalesAndCorpsejack();

        chooseReplacement("Hardened Scales");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(findPermanent(player1, "Pentavus").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(12);
    }

    @Test
    @DisplayName("applying the doubler before Hardened Scales makes the creature enter with eleven counters")
    void doublerThenScalesEntersWithEleven() {
        castPentavusWithScalesAndCorpsejack();

        chooseReplacement("Corpsejack Menace");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(findPermanent(player1, "Pentavus").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(11);
    }

    @Test
    @DisplayName("the creature enters and can be used normally once the order is chosen")
    void creatureIsUsableAfterOrderChosen() {
        castPentavusWithScalesAndCorpsejack();
        chooseReplacement("Hardened Scales");

        Permanent pentavus = findPermanent(player1, "Pentavus");
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(pentavus),
                0, null, null);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Pentavite")).hasSize(1);
        assertThat(pentavus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(11);
    }

    @Test
    @DisplayName("offers the replacement order for a creature returned to the battlefield with a counter")
    void controllerChoosesOrderForUndyingReturn() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent geist = harness.addToBattlefieldAndReturn(player1, new StranglerootGeist());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, geist.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(findPermanents(player1, "Strangleroot Geist")).isEmpty();

        chooseReplacement("Hardened Scales");

        assertThat(findPermanent(player1, "Strangleroot Geist").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(4);
    }

    @Test
    @DisplayName("applying the doubler first to an undying return gives three counters")
    void doublerFirstForUndyingReturn() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent geist = harness.addToBattlefieldAndReturn(player1, new StranglerootGeist());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, geist.getId());
        harness.passBothPriorities();
        chooseReplacement("Corpsejack Menace");

        assertThat(findPermanent(player1, "Strangleroot Geist").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("adds one counter to a creature returning by undying with another source's counter")
    void addsOneToUndyingReturnWithAnotherSourcesCounter() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent geist = harness.addToBattlefieldAndReturn(player1, new StranglerootGeist());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, geist.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Strangleroot Geist").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("adds one counter to a devouring creature that also gets another source's counter")
    void addsOneToDevourCountersWithAnotherSourcesCounter() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.castFromHand(player1, new GorgerWurm(), "{3}{R}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        assertThat(findPermanent(player1, "Gorger Wurm").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("offers the replacement order once for a devouring creature's counters")
    void offersOrderOnceForDevourCounters() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.castFromHand(player1, new GorgerWurm(), "{3}{R}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        chooseReplacement("Hardened Scales");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(findPermanent(player1, "Gorger Wurm").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(4);
    }

    @Test
    @DisplayName("adds one counter to a Spark Double copy that also gets another source's counter")
    void addsOneToSparkDoubleCopyWithAnotherSourcesCounter() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        SparkDouble sparkDouble = new SparkDouble();

        harness.castFromHand(player1, sparkDouble, "{3}{U}");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(sparkDouble.getId()))
                .findFirst().orElseThrow();
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("adds one counter to a creature entering with counters for what it sacrificed and another source's counter")
    void addsOneToAsEntersSacrificeCountersWithAnotherSourcesCounter() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.castFromHand(player1, new ShimatsuTheBloodcloaked(), "{3}{R}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        assertThat(findPermanent(player1, "Shimatsu the Bloodcloaked").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("adds one counter to a creature entering with counters for the cards it exiled and another source's counter")
    void addsOneToAsEntersExileCountersWithAnotherSourcesCounter() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        GrizzlyBears exiled = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(exiled));
        harness.setHand(player1, List.of(new MimeoplasmReveredOne()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 1);
        harness.handleMultipleCardsChosen(player1, List.of(exiled.getId()));

        assertThat(findPermanent(player1, "Mimeoplasm, Revered One").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(5);
    }

    @Test
    @DisplayName("adds one counter to a creature returned from the graveyard with a counter and another source's counter")
    void addsOneToGraveyardReturnCounterWithAnotherSourcesCounter() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        addCreatureReady(player1, new PhoenixChick());
        addCreatureReady(player1, new PhoenixChick());
        addCreatureReady(player1, new PhoenixChick());
        PhoenixChick chick = new PhoenixChick();
        harness.setGraveyard(player1, List.of(chick));
        giveManaSource(player1);
        harness.addMana(player1, ManaColor.RED, 2);

        declareAttackers(List.of(2, 3, 4));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.handleMayAbilityChosen(player1, true));

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(chick.getId()))
                .findFirst().orElseThrow();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    private void castPentavusWithScalesAndCorpsejack() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.setHand(player1, List.of(new Pentavus()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    /**
     * Gets Tenacious Pup's boon, then casts Pentavus (five +1/+1 counters of its own) and resolves the boon's
     * trigger, which grants the spell one more; Pentavus is left on the stack.
     */
    private void castPentavusAfterTenaciousPupBoon() {
        harness.setHand(player1, List.of(new TenaciousPup(), new Pentavus()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.COLORLESS, 7);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    private void chooseReplacement(String sourceName) {
        var choice = (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith(sourceName))
                .findFirst().orElseThrow());
    }

    @Test
    @DisplayName("Its controller orders the counter replacements of a monstrosity, and it becomes monstrous")
    void monstrosityAsksForTheReplacementOrder() {
        addScalesAndMenace();
        Permanent asp = addCreatureReady(player1, new NessianAsp());
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.activateAbility(player1, 2, null, null);
        harness.passBothPriorities();

        assertThat(asp.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        chooseScalesFirst();

        assertThat(asp.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(10);
        assertThat(asp.isMonstrous()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Its controller orders the counter replacements of evolve, and the creature evolves with the answer")
    void evolveAsksForTheReplacementOrder() {
        addScalesAndMenace();
        Permanent krasis = harness.addToBattlefieldAndReturn(player1, new RenegadeKrasis());

        harness.castFromHand(player1, new HillGiant(), "{3}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(krasis.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        chooseScalesFirst();

        assertThat(krasis.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.stack).singleElement()
                .satisfies(trigger -> {
                    assertThat(trigger.getSourcePermanentId()).isEqualTo(krasis.getId());
                    assertThat(trigger.getEffectsToResolve()).noneMatch(EvolveEffect.class::isInstance);
                });
    }

    @Test
    @DisplayName("Its controller orders the counter replacements of explore, then is asked about the revealed card")
    void exploreAsksForTheReplacementOrder() {
        addScalesAndMenace();
        harness.setLibrary(player1, List.of(new Shock(), new Shock()));

        harness.castFromHand(player1, new MerfolkBranchwalker(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent branchwalker = findPermanent(player1, "Merfolk Branchwalker");
        assertThat(branchwalker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        chooseScalesFirst();

        assertThat(branchwalker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The replacement order is asked for once the creature to bolster is chosen")
    void bolsterAsksForTheReplacementOrderAfterTheCreature() {
        addScalesAndMenace();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AbzanAdvantage()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        chooseScalesFirst();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    private void addScalesAndMenace() {
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
    }

    /** The options are numbered in battlefield order: Hardened Scales is the first. */
    private void chooseScalesFirst() {
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleListChoice(player1, "1");
    }
}
