package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AntQueen;
import com.github.laxika.magicalvibes.cards.b.BountyOfTheHunt;
import com.github.laxika.magicalvibes.cards.b.BribeTaker;
import com.github.laxika.magicalvibes.cards.c.CaitCageBrawler;
import com.github.laxika.magicalvibes.cards.c.Cannibalize;
import com.github.laxika.magicalvibes.cards.c.Chitterspitter;
import com.github.laxika.magicalvibes.cards.c.Colossapede;
import com.github.laxika.magicalvibes.cards.c.CommonBond;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.d.DreadWight;
import com.github.laxika.magicalvibes.cards.e.ExoticPets;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.cards.g.GristTheHungerTide;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GutterGrime;
import com.github.laxika.magicalvibes.cards.h.HalvingSeason;
import com.github.laxika.magicalvibes.cards.h.HypnoticGrifter;
import com.github.laxika.magicalvibes.cards.i.IntrudeOnTheMind;
import com.github.laxika.magicalvibes.cards.i.InvokeTheAncients;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.j.JaredCarthalion;
import com.github.laxika.magicalvibes.cards.k.KathrilAspectWarper;
import com.github.laxika.magicalvibes.cards.k.KjeldoranJavelineer;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.m.MenacingOgre;
import com.github.laxika.magicalvibes.cards.o.OutOfTime;
import com.github.laxika.magicalvibes.cards.p.PirImaginativeRascal;
import com.github.laxika.magicalvibes.cards.q.QuarryHauler;
import com.github.laxika.magicalvibes.cards.s.ScavengingOoze;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.Tetravus;
import com.github.laxika.magicalvibes.cards.w.WickedSlumber;
import com.github.laxika.magicalvibes.cards.z.ZackFair;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AdjustEachCounterKindOnTargetEffect;
import com.github.laxika.magicalvibes.model.effect.BlightEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CumulativeUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawDiscardAndConniveEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutAllCreaturesUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PutSlimeCounterAndCreateOozeTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TimeTravelEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentCreatedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The counters an effect puts before it goes on, or before it asks for its next choice, wait for the affected player to
 * order the counter replacements (CR 616.1), and what follows reads the counters that were really put.
 */
@CardUsed({AntQueen.class, BountyOfTheHunt.class, BribeTaker.class, CaitCageBrawler.class, Cannibalize.class,
        Chitterspitter.class, Colossapede.class, CommonBond.class, DoublingSeason.class, DreadWight.class,
        ExoticPets.class, GlacialWall.class, GristTheHungerTide.class, GrizzlyBears.class,
        GutterGrime.class, HalvingSeason.class, HypnoticGrifter.class, IntrudeOnTheMind.class,
        InvokeTheAncients.class, Island.class, JaredCarthalion.class, KathrilAspectWarper.class,
        KjeldoranJavelineer.class, LeoninScimitar.class, MenacingOgre.class, OutOfTime.class,
        PirImaginativeRascal.class, QuarryHauler.class, ScavengingOoze.class, SerraAngel.class,
        Tetravus.class, WickedSlumber.class, ZackFair.class})
class CounterReplacementOrderInEffectsTest extends BaseCardTest {

    /** Which of "twice that many" (Doubling Season) and "that many plus one" (Pir) is applied first. */
    enum Order {
        DOUBLED_FIRST("Doubling Season"), PLUS_ONE_FIRST("Pir, Imaginative Rascal");

        private final String source;

        Order(String source) {
            this.source = source;
        }

        /** How many counters {@code count} become. */
        int of(int count) {
            return this == DOUBLED_FIRST ? 2 * count + 1 : 2 * (count + 1);
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Counters distributed among targets are ordered for each target")
    void distributedAmongTargets(Order order) {
        Permanent first = addCreatureReady(player1, new Colossapede());
        Permanent second = addCreatureReady(player1, new Colossapede());
        addReplacements(player1);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BountyOfTheHunt()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castInstant(player1, 0, Map.of(first.getId(), 2, second.getId(), 1));
        harness.passBothPriorities();
        choose(player1, order);
        choose(player1, order);

        List<Integer> put = List.of(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE),
                second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE));
        assertThat(put).containsExactly(order.of(2), order.of(1));

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(TurnStep.CLEANUP);
        resolveAllTriggers();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("A counter put on a combat opponent at end of combat is ordered by that creature's controller")
    void onACombatOpponent(Order order) {
        Permanent wight = addCreatureReady(player1, new DreadWight());
        wight.setAttacking(true);
        Permanent wall = addCreatureReady(player2, new GlacialWall());
        addReplacements(player2);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        if (gd.currentStep != TurnStep.END_OF_COMBAT) {
            harness.passUntil(TurnStep.END_OF_COMBAT);
        }
        harness.passBothPriorities();
        choose(player2, order);

        assertThat(wall.getCounterCount(CounterType.PARALYZATION)).isEqualTo(order.of(1));
        assertThat(wall.isTapped()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Kathril gets a +1/+1 counter for each keyword counter really put")
    void keywordCountersThenPlusOneCounters(Order order) {
        harness.setGraveyard(player1, List.of(new SerraAngel()));
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent kathril = addCreatureReady(player1, new KathrilAspectWarper());
        addReplacements(player1);

        push(kathril, new PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect(
                List.of(CounterType.FLYING, CounterType.VIGILANCE)));
        harness.passBothPriorities();
        for (int keyword = 0; keyword < 2; keyword++) {
            harness.handlePermanentChosen(player1, bears.getId());
            choose(player1, order);
        }
        choose(player1, order);

        assertThat(bears.getCounterCount(CounterType.FLYING)).isEqualTo(order.of(1));
        assertThat(bears.getCounterCount(CounterType.VIGILANCE)).isEqualTo(order.of(1));
        assertThat(kathril.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(2 * order.of(1)));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The Ooze Gutter Grime creates comes after its ordered slime counters")
    void slimeCounterThenOoze(Order order) {
        Permanent grime = harness.addToBattlefieldAndReturn(player1, new GutterGrime());
        addReplacements(player1);

        push(grime, new PutSlimeCounterAndCreateOozeTokenEffect());
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Ooze")).isEmpty();
        choose(player1, order);

        assertThat(grime.getCounterCount(CounterType.SLIME)).isEqualTo(order.of(1));
        List<Permanent> oozes = findPermanents(player1, "Ooze");
        assertThat(oozes).hasSize(2).allSatisfy(ooze ->
                assertThat(gqs.getEffectivePower(gd, ooze)).isEqualTo(order.of(1)));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Zack Fair's Equipment is attached after its counters are ordered")
    void sacrificedPermanentsCountersThenEquipment(Order order) {
        Permanent zack = addCreatureReady(player1, new ZackFair());
        zack.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        scimitar.setAttachedTo(zack.getId());
        addReplacements(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        choose(player1, order);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
        assertThat(scimitar.getAttachedTo()).isEqualTo(target.getId());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("What blighting a creature does follows the ordered -1/-1 counters")
    void blightThenDraw(Order order) {
        Permanent colossapede = addCreatureReady(player1, new Colossapede());
        addReplacements(player1);
        harness.setHand(player1, List.of());

        push(colossapede, new BlightEffect(1, new DrawCardEffect(1)));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, colossapede.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        choose(player1, order);

        assertThat(colossapede.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(order.of(1));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Each time travel orders its counters before the next one is made")
    void repeatedTimeTravel(Order order) {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.TIME, 1);
        addReplacements(player1);

        push(bears, new TimeTravelEffect(2));
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ADD");
        choose(player1, order);
        assertThat(bears.getCounterCount(CounterType.TIME)).isEqualTo(1 + order.of(1));
        harness.handleListChoice(player1, "ADD");
        choose(player1, order);

        assertThat(bears.getCounterCount(CounterType.TIME)).isEqualTo(1 + 2 * order.of(1));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Each counter put on either of two targets is ordered before the next is chosen")
    void onEitherTarget(Order order) {
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        addReplacements(player1);
        harness.setHand(player1, List.of(new WickedSlumber()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveInstant(player1, 0, List.of(first.getId(), second.getId()));
        harness.handlePermanentChosen(player1, first.getId());
        choose(player1, order);
        harness.handlePermanentChosen(player1, second.getId());
        choose(player1, order);

        assertThat(first.getCounterCount(CounterType.STUN)).isEqualTo(order.of(1));
        assertThat(second.getCounterCount(CounterType.STUN)).isEqualTo(order.of(1));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Each kind of counter put on the Fish tokens is ordered before the next kind's token is chosen")
    void eachKindOnEitherToken(Order order) {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        bears.setCounterCount(CounterType.CHARGE, 1);
        addReplacements(player1);

        harness.castFromHand(player1, new ExoticPets(), "{1}{W}{U}");
        harness.passBothPriorities();
        Permanent fish = findPermanents(player1, "Fish").getFirst();
        for (int kind = 0; kind < 2; kind++) {
            harness.handlePermanentChosen(player1, fish.getId());
            choose(player1, order);
        }

        assertThat(fish.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
        assertThat(fish.getCounterCount(CounterType.CHARGE)).isEqualTo(order.of(1));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("X counters put on a created token are ordered")
    void xCountersOnACreatedToken(Order order) {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addReplacements(player1);

        push(bears, new CreateXTokenWithXCountersEffect(new CreateTokenEffect("Fractal", 0, 0, CardColor.GREEN,
                List.of(CardSubtype.FRACTAL), Set.of(), Set.of()), new Fixed(3),
                CounterType.PLUS_ONE_PLUS_ONE));
        harness.passBothPriorities();
        // Doubling Season also doubles the token.
        choose(player1, order);
        choose(player1, order);

        assertThat(findPermanents(player1, "Fractal")).hasSize(2).allSatisfy(fractal ->
                assertThat(fractal.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(3)));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Grist's process is repeated once its loyalty counter is ordered")
    void loyaltyCounterThenRepeat(Order order) {
        Permanent grist = addCreatureReady(player1, new GristTheHungerTide());
        grist.setCounterCount(CounterType.LOYALTY, 3);
        addReplacements(player1);
        harness.setLibrary(player1, List.of(new AntQueen(), new GrizzlyBears(), new GrizzlyBears()));
        CardEffect process = grist.getCard().getActivatedAbilities().getFirst().getEffects().getFirst();

        push(grist, process);
        harness.passBothPriorities();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        choose(player1, order);

        assertThat(grist.getCounterCount(CounterType.LOYALTY)).isEqualTo(3 + order.of(1));
        assertThat(findPermanents(player1, "Insect")).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Menacing Ogre's counters for the highest number are ordered")
    void secretNumberCounters(Order order) {
        Permanent ogre = addCreatureReady(player1, new MenacingOgre());
        addReplacements(player1);

        push(ogre, ogre.getCard().getTriggeredAbilities().getFirst().effects().stream()
                .map(EffectRegistration::effect).toArray(CardEffect[]::new));
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 5);
        harness.handleXValueChosen(player2, 5);
        choose(player1, order);

        assertThat(ogre.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(2));
        harness.assertLife(player1, 15);
        harness.assertLife(player2, 15);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Cait's counters for the discard of the greatest mana value are ordered")
    void greatestDiscardCounters(Order order) {
        Permanent cait = addCreatureReady(player1, new CaitCageBrawler());
        addReplacements(player1);
        harness.setHand(player1, List.of(new GrizzlyBears()));

        push(cait, cait.getCard().getTriggeredAbilities().getFirst().effects().stream()
                .map(EffectRegistration::effect).toArray(CardEffect[]::new));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        choose(player1, order);

        assertThat(cait.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(2));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Scavenging Ooze's life gain follows its ordered counter")
    void counterThenLifeGain(Order order) {
        Permanent ooze = addCreatureReady(player1, new ScavengingOoze());
        addReplacements(player1);
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 0, null, bears.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.assertLife(player1, 20);
        choose(player1, order);

        assertThat(ooze.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
        harness.assertLife(player1, 21);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("A creature sacrificed for a counter gives it in the chosen order")
    void sacrificeForACounter(Order order) {
        Permanent spitter = harness.addToBattlefieldAndReturn(player1, new Chitterspitter());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addReplacements(player1);

        push(spitter, UnlessPaysEffect.youMayPay(
                new SacrificePermanentCost(new PermanentIsCreaturePredicate(), "creature", false),
                PutCountersEffect.onSelf(CounterType.ACORN)), new DrawCardEffect(1));
        harness.setHand(player1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        choose(player1, order);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(spitter.getCounterCount(CounterType.ACORN)).isEqualTo(order.of(1));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The cards of a connive are discarded before its counters are ordered")
    void connive(Order order) {
        Permanent grifter = addCreatureReady(player1, new HypnoticGrifter());
        addReplacements(player1);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Colossapede(), new GrizzlyBears()));

        push(grifter, new DrawDiscardAndConniveEffect(new Fixed(2)));
        harness.passBothPriorities();
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player1, 0);
        }
        choose(player1, order);

        assertThat(grifter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(2));
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Counters equal to each target's number of colors are ordered for each target")
    void countersForEachColor(Order order) {
        Permanent jared = addCreatureReady(player1, new JaredCarthalion());
        jared.setCounterCount(CounterType.LOYALTY, 6);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addReplacements(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(bears.getId()));
        harness.passBothPriorities();
        choose(player1, order);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Tetravus's counters for the exiled tokens are ordered")
    void countersForExiledTokens(Order order) {
        Permanent tetravus = addCreatureReady(player1, new Tetravus());
        Permanent token = addCreatureReady(player1, new GrizzlyBears());
        gd.sourceCreatedTokens.put(tetravus.getId(), new HashSet<>(List.of(token.getId())));
        addReplacements(player1);

        push(tetravus, SequenceEffect.of(
                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.eachPlayer(),
                        new PermanentCreatedBySourcePredicate()), "any number of tokens created with Tetravus"),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, new AmountThisWay(StepKind.EXILE))));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(token.getId()));
        choose(player1, order);

        assertThat(tetravus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Each kind of counter added to a target is ordered before the next kind is asked for")
    void eachKindAddedToATarget(Order order) {
        Permanent hauler = addCreatureReady(player1, new QuarryHauler());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        bears.setCounterCount(CounterType.CHARGE, 1);
        addReplacements(player1);

        push(hauler, bears, new AdjustEachCounterKindOnTargetEffect());
        harness.passBothPriorities();
        for (int kind = 0; kind < 2; kind++) {
            harness.handleListChoice(player1, "ADD");
            choose(player1, order);
        }

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1 + order.of(1));
        assertThat(bears.getCounterCount(CounterType.CHARGE)).isEqualTo(1 + order.of(1));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Each keyword counter chosen for a created token is ordered before the next token's is chosen")
    void chosenKeywordCounterForEachToken(Order order) {
        addReplacements(player1);

        harness.castFromHand(player1, new InvokeTheAncients(), "{1}{G}{G}{G}{G}");
        harness.passBothPriorities();
        List<Permanent> spirits = findPermanents(player1, "Spirit");
        for (int spirit = 0; spirit < spirits.size(); spirit++) {
            harness.handleListChoice(player1, "reach");
            choose(player1, order);
        }

        assertThat(spirits).hasSize(4).allSatisfy(spirit ->
                assertThat(spirit.getCounterCount(CounterType.REACH)).isEqualTo(order.of(1)));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Cumulative upkeep asks for the payment of the age counters really there")
    void ageCounterThenPayment(Order order) {
        Permanent javelineer = addCreatureReady(player1, new KjeldoranJavelineer());
        addReplacements(player1);

        push(javelineer, new CumulativeUpkeepEffect("{1}"));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.passBothPriorities();
        choose(player1, order);
        assertThat(javelineer.getCounterCount(CounterType.AGE)).isEqualTo(order.of(1));
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Kjeldoran Javelineer");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(5 - order.of(1));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Counters that are instructions of their own are ordered one by one")
    void separateInstructions(Order order) {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent colossapede = addCreatureReady(player1, new Colossapede());
        addReplacements(player1);
        harness.setHand(player1, List.of(new CommonBond()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0, List.of(bears.getId(), colossapede.getId()));
        harness.passBothPriorities();
        choose(player1, order);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
        choose(player1, order);

        assertThat(colossapede.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Each kind of counter chosen for a creature is ordered before the next kind is asked for")
    void eachChosenKindOnTheSource(Order order) {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.CHARGE, 1);
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addReplacements(player1);

        harness.castFromHand(player1, new BribeTaker(), "{5}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, "charge counters");
        choose(player1, order);
        harness.handleListChoice(player1, "+1/+1 counters");
        choose(player1, order);

        Permanent bribeTaker = findPermanent(player1, "Bribe Taker");
        assertThat(bribeTaker.getCounterCount(CounterType.CHARGE)).isEqualTo(order.of(1));
        assertThat(bribeTaker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(1));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("Cannibalize's counters on the other creature are ordered by that creature's controller")
    void onTheOtherTarget(Order order) {
        Permanent wall = addCreatureReady(player2, new GlacialWall());
        Permanent colossapede = addCreatureReady(player2, new Colossapede());
        addReplacements(player2);
        harness.setHand(player1, List.of(new Cannibalize()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, List.of(wall.getId(), colossapede.getId()));
        harness.handlePermanentChosen(player1, wall.getId());
        choose(player2, order);

        assertThat(colossapede.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(2));
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The counters for the cards put into the graveyard are ordered for the created Thopter")
    void countersOnTheCreatedThopter(Order order) {
        addReplacements(player1);
        Card island = new Island();
        harness.setLibrary(player1, List.of(island, new Island(), new Island(), new Island(), new Island()));
        harness.setHand(player1, List.of(new IntrudeOnTheMind()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(island.getId()));
        harness.handleMayAbilityChosen(player2, true);
        choose(player1, order);
        while (gd.interaction.isAwaitingInput()) {
            choose(player1, order);
        }

        assertThat(findPermanents(player1, "Thopter")).isNotEmpty().anySatisfy(thopter ->
                assertThat(thopter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(4)));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The time counters for the creatures phased out are ordered")
    void timeCountersForCreaturesPhasedOut(Order order) {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent outOfTime = harness.addToBattlefieldAndReturn(player1, new OutOfTime());
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player2, new HalvingSeason());
        String first = order == Order.DOUBLED_FIRST ? "Doubling Season" : "Halving Season";

        push(outOfTime, new PhaseOutAllCreaturesUntilSourceLeavesEffect());
        harness.passBothPriorities();
        choose(player1, first);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        // 3 x 2 / 2 or, halved first and rounded down, 1 x 2.
        assertThat(outOfTime.getCounterCount(CounterType.TIME)).isEqualTo(order == Order.DOUBLED_FIRST ? 3 : 2);
    }

    private void addReplacements(Player player) {
        harness.addToBattlefield(player, new DoublingSeason());
        harness.addToBattlefield(player, new PirImaginativeRascal());
    }

    private void push(Permanent source, CardEffect... effects) {
        push(source, null, effects);
    }

    private void push(Permanent source, Permanent target, CardEffect... effects) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.stack.add(TestStackDoor.triggered(source.getCard(), player1.getId(),
                source.getCard().getName() + "'s ability", new ArrayList<>(List.of(effects)),
                target == null ? null : target.getId(), source.getId()));
    }

    private void choose(Player player, Order order) {
        choose(player, order.source);
    }

    private void choose(Player player, String source) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleListChoice(player, choice.options().stream()
                .filter(option -> option.startsWith(source)).findFirst().orElseThrow());
    }
}
