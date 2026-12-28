package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.b.BearUmbra;
import com.github.laxika.magicalvibes.cards.c.CanoptekWraith;
import com.github.laxika.magicalvibes.cards.c.CrookedScales;
import com.github.laxika.magicalvibes.cards.d.Demolish;
import com.github.laxika.magicalvibes.cards.d.DralnuLichLord;
import com.github.laxika.magicalvibes.cards.f.Foratog;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FreneticEfreet;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HarmoniousEmergence;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LichsDuelMastery;
import com.github.laxika.magicalvibes.cards.m.MoggAssassin;
import com.github.laxika.magicalvibes.cards.n.NettletoothDjinn;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PlanarChaos;
import com.github.laxika.magicalvibes.cards.p.PreferredSelection;
import com.github.laxika.magicalvibes.cards.r.RatchetBomb;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.s.ShelteredValley;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SnakeUmbra;
import com.github.laxika.magicalvibes.cards.s.SpeedbroodStalker;
import com.github.laxika.magicalvibes.cards.s.SplendidReclamation;
import com.github.laxika.magicalvibes.cards.s.SteelHellkite;
import com.github.laxika.magicalvibes.cards.t.TheDoctorsTomb;
import com.github.laxika.magicalvibes.cards.t.Thragtusk;
import com.github.laxika.magicalvibes.cards.v.ViashinoSandswimmer;
import com.github.laxika.magicalvibes.cards.w.WheelOfSunAndMoon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BearUmbra.class, CanoptekWraith.class, CrookedScales.class, Demolish.class, DralnuLichLord.class, Forest.class,
        Foratog.class, FreneticEfreet.class, GrizzlyBears.class, HarmoniousEmergence.class, HillGiant.class, LichsDuelMastery.class,
        MoggAssassin.class, NettletoothDjinn.class, Plains.class, PlanarChaos.class, PreferredSelection.class,
        RatchetBomb.class, RestInPeace.class, ShelteredValley.class, Shock.class, SpeedbroodStalker.class,
        SnakeUmbra.class, SplendidReclamation.class, SteelHellkite.class, TheDoctorsTomb.class, Thragtusk.class, ViashinoSandswimmer.class, WheelOfSunAndMoon.class})
@DisplayName("A permanent that leaves while nobody could be asked which replacement effect applies")
class HeldPermanentTest extends BaseCardTest {

    private static final String LIBRARY = "Put it on the bottom of its owner's library";
    private static final String EXILE = "Exile it";

    /** Every card of player 1's that would be put into a graveyard is exiled or goes to the bottom of the library. */
    @BeforeEach
    void setUpReplacements() {
        harness.addToBattlefield(player2, new RestInPeace());
        harness.addToBattlefieldAndReturn(player2, new WheelOfSunAndMoon()).setAttachedTo(player1.getId());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
    }

    /** Answers the question about {@code left}, the last one held, and follows it where it goes. */
    private void answerFor(Permanent left, String option) {
        choose(left, option);
        assertWent(left, option);
    }

    private void choose(Permanent left, String option) {
        assertThat(harness.optionLabels(player1)).contains(LIBRARY, EXILE);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(left);
        harness.handleListChoice(player1, option);
    }

    private void assertWent(Permanent left, String option) {
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(left.getOriginalCard());
        assertThat(option.equals(LIBRARY) ? gd.playerDecks.get(player1.getId())
                : gd.getPlayerExiledCards(player1.getId())).contains(left.getOriginalCard());
    }

    private void assertNothingIsLeftOpen() {
        assertThat(gd.heldMoves).isEmpty();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Umbra armor destroys its Aura in a state-based check, and the Aura's controller chooses where it goes")
    void umbraArmorInAStateBasedCheck() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent umbra = harness.addToBattlefieldAndReturn(player1, new BearUmbra());
        umbra.setAttachedTo(creature.getId());
        creature.setMarkedDamage(4);

        harness.runStateBasedActions();
        answerFor(umbra, LIBRARY);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(creature.getMarkedDamage()).isZero();
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Harmonious Emergence is sacrificed instead of the land, and its controller chooses where it goes")
    void auraSacrificedInstead() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HarmoniousEmergence());
        aura.setAttachedTo(forest.getId());
        harness.setHand(player2, List.of(new Demolish()));
        harness.addMana(player2, ManaColor.RED, 4);
        harness.forceActivePlayer(player2);

        harness.castSorcery(player2, 0, forest.getId());
        harness.passBothPriorities();
        answerFor(aura, EXILE);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(forest);
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("A creature sacrificed for a lost coin flip")
    void lostCoinFlips() {
        Permanent sandswimmer = addCreatureReady(player1, new ViashinoSandswimmer());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceCoinFlips(false);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        answerFor(sandswimmer, EXILE);
        assertNothingIsLeftOpen();

        Permanent efreet = addCreatureReady(player1, new FreneticEfreet());
        harness.forceCoinFlips(false);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        answerFor(efreet, LIBRARY);
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Planar Chaos sacrificed for the coin flip of its controller's upkeep")
    void planarChaosInUpkeep() {
        Permanent chaos = harness.addToBattlefieldAndReturn(player1, new PlanarChaos());
        harness.forceCoinFlips(false);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        answerFor(chaos, LIBRARY);

        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("A creature Mogg Assassin's coin flip destroys")
    void moggAssassin() {
        addCreatureReady(player2, new MoggAssassin());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.forceCoinFlips(true);

        harness.activateAbility(player2, 2, null, target.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        answerFor(target, EXILE);

        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("The creature Crooked Scales' won coin flip destroys")
    void crookedScales() {
        Permanent scales = addCreatureReady(player2, new CrookedScales());
        Permanent own = addCreatureReady(player2, new GrizzlyBears());
        Permanent opposing = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.forceCoinFlips(true);

        harness.activateAbilityWithMultiTargets(player2, gd.playerBattlefields.get(player2.getId()).indexOf(scales), 0,
                List.of(own.getId(), opposing.getId()));
        harness.passBothPriorities();
        answerFor(opposing, LIBRARY);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(own);
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Each permanent Ratchet Bomb destroys is asked about, whether or not Rest in Peace is among them")
    void ratchetBomb() {
        addCreatureReady(player2, new RatchetBomb()).setCounterCount(CounterType.CHARGE, 2);
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);

        harness.activateAbility(player2, 2, 1, null, null);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof RestInPeace);
        choose(first, EXILE);
        assertThat(gd.heldMoves).hasSize(2);
        answerFor(second, LIBRARY);
        assertWent(first, EXILE);

        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Each permanent Steel Hellkite destroys")
    void steelHellkite() {
        Permanent hellkite = addCreatureReady(player2, new SteelHellkite());
        DamageHistoryFixtures.damageBySourceToPlayer(gd, hellkite.getId(), player1.getId(), true);
        Permanent giant = addCreatureReady(player1, new HillGiant());
        harness.forceActivePlayer(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.activateAbility(player2, 2, 1, 4, null);
        harness.passBothPriorities();
        answerFor(giant, EXILE);

        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Permanents sacrificed instead of the damage a spell deals to Dralnu, Lich Lord")
    void dralnuDealtDamageByASpell() {
        Permanent dralnu = addCreatureReady(player1, new DralnuLichLord());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, dralnu.getId());
        choose(dralnu, EXILE);
        answerFor(bears, LIBRARY);
        assertWent(dralnu, EXILE);

        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Permanents sacrificed instead of the combat damage dealt to Dralnu, Lich Lord")
    void dralnuDealtCombatDamage() {
        Permanent dralnu = addCreatureReady(player1, new DralnuLichLord());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        dralnu.setBlocking(true);
        blockAttackerAt(dralnu, 2);

        resolveCombat(player2);
        answerFor(dralnu, LIBRARY);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(attacker);
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Canoptek Wraith sacrificed for the payment it was offered, before its search goes on")
    void canoptekWraith() {
        Permanent wraith = addCreatureReady(player1, new CanoptekWraith());
        wraith.setAttacking(true);
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.addToBattlefield(player1, new Forest());
        giveManaSource(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.handleMayAbilityChosen(player1, true);
        answerFor(wraith, EXILE);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, plains.getId());
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Preferred Selection sacrificed for the payment it was offered, before the card is chosen")
    void preferredSelection() {
        giveManaSource(player1);
        Permanent selection = harness.addToBattlefieldAndReturn(player1, new PreferredSelection());
        Card top = new Foratog();
        Card second = new NettletoothDjinn();
        harness.setLibrary(player1, List.of(top, second, new Forest(), new Forest()));
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.handleMayAbilityChosen(player1, true);
        answerFor(selection, LIBRARY);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).contains(second);
        assertThat(gd.playerDecks.get(player1.getId())).first().isSameAs(top);
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Sheltered Valley sacrificed as another one is played")
    void shelteredValleyPlayed() {
        Permanent old = harness.addToBattlefieldAndReturn(player1, new ShelteredValley());
        harness.setHand(player1, List.of(new ShelteredValley()));

        harness.playLand(player1, 0);
        answerFor(old, EXILE);

        harness.assertOnBattlefield(player1, "Sheltered Valley");
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Sheltered Valley sacrificed as another one enters with other lands")
    void shelteredValleyEntersWithOthers() {
        Permanent old = harness.addToBattlefieldAndReturn(player1, new ShelteredValley());
        harness.setGraveyard(player1, List.of(new Forest(), new ShelteredValley()));
        harness.setHand(player1, List.of(new SplendidReclamation()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castAndResolveSorcery(player1, 0, 0);
        answerFor(old, LIBRARY);
        if (gd.interaction.isAwaitingInput()) {
            harness.handleListChoice(player1, EXILE);
        }

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(old)
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactlyInAnyOrder("Forest", "Sheltered Valley");
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("Both permanents sacrificed for Speedbrood Stalker")
    void speedbroodStalker() {
        Permanent secret = addCreatureReady(player1, new GrizzlyBears());
        Permanent chosen = addCreatureReady(player1, new HillGiant());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new SpeedbroodStalker()));
        harness.addMana(player2, ManaColor.BLACK, 5);
        harness.castCreature(player2, 0, player1.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player2, List.of(secret.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(chosen.getId()));

        for (int asked = 0; asked < 2; asked++) {
            harness.handleListChoice(player1, EXILE);
        }

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .contains(secret.getOriginalCard(), chosen.getOriginalCard());
        assertNothingIsLeftOpen();
    }

    /** Mogg Assassin's flip destroys {@code target}, which its controller chose. */
    private void destroyWithMoggAssassin(Permanent target) {
        Permanent assassin = addCreatureReady(player2, new MoggAssassin());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.forceCoinFlips(true);
        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(assassin), null,
                target.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Of two umbra armors on a creature a coin flip destroys, its controller chooses which is destroyed")
    void twoUmbraArmors() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent kept = harness.addToBattlefieldAndReturn(player1, new BearUmbra());
        kept.setAttachedTo(creature.getId());
        Permanent used = harness.addToBattlefieldAndReturn(player1, new SnakeUmbra());
        used.setAttachedTo(creature.getId());

        destroyWithMoggAssassin(creature);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature, kept, used);
        assertThat(harness.optionLabels(player1)).hasSize(2);
        harness.handleListChoice(player1, harness.optionLabels(player1).stream()
                .filter(label -> label.contains("Snake Umbra")).findFirst().orElseThrow());
        answerFor(used, LIBRARY);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature, kept).doesNotContain(used);
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("A shield counter chosen over umbra armor for a creature a coin flip destroys leaves the Aura alone")
    void shieldCounterOverUmbraArmor() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        creature.setCounterCount(CounterType.SHIELD, 1);
        Permanent umbra = harness.addToBattlefieldAndReturn(player1, new BearUmbra());
        umbra.setAttachedTo(creature.getId());

        destroyWithMoggAssassin(creature);

        assertThat(gd.simulationCopy().heldDestructions).isEqualTo(gd.heldDestructions).hasSize(1);
        harness.handleListChoice(player1, "Remove a shield counter");

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature, umbra);
        assertThat(creature.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(gd.heldDestructions).isEmpty();
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("A leaves-the-battlefield ability triggers once its permanent has gone where its controller chose")
    void leavesTheBattlefieldTrigger() {
        Permanent thragtusk = addCreatureReady(player1, new Thragtusk());

        destroyWithMoggAssassin(thragtusk);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() instanceof Thragtusk);
        assertThat(gd.simulationCopy().heldMoves).hasSize(1);
        answerFor(thragtusk, EXILE);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(token -> assertThat(token.getCard().isToken()).isTrue());
        assertNothingIsLeftOpen();
    }

    @Test
    @DisplayName("The life loss of the exile chosen for a creature is replaced by a sacrifice that is asked about too")
    void aLifeLossOfTheChosenExileSacrificesLichsDuelMastery() {
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player2.getId();
        gd.planechase.faceUp.add(new PlanarObject(new TheDoctorsTomb(), gd.nextTimestamp()));
        harness.setLife(player1, 20);
        Permanent mastery = harness.addToBattlefieldAndReturn(player1, new LichsDuelMastery());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        destroyWithMoggAssassin(bears);
        String tomb = harness.optionLabels(player1).stream()
                .filter(label -> !label.equals(LIBRARY) && !label.equals(EXILE)).findFirst().orElseThrow();
        choose(bears, tomb);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears.getOriginalCard());
        answerFor(mastery, LIBRARY);

        harness.assertLife(player1, 20);
        assertThat(gd.heldMoves).isEmpty();
    }
}
