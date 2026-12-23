package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.d.DisdainfulStroke;
import com.github.laxika.magicalvibes.cards.m.MentalMisstep;
import com.github.laxika.magicalvibes.cards.k.KalainReclusivePainter;
import com.github.laxika.magicalvibes.cards.k.KulrathMystic;
import com.github.laxika.magicalvibes.cards.n.Nix;
import com.github.laxika.magicalvibes.cards.s.SapVitality;
import com.github.laxika.magicalvibes.cards.s.SmaugWickedWorm;
import com.github.laxika.magicalvibes.cards.t.TheIncredibleHulk;
import com.github.laxika.magicalvibes.cards.w.WilyGoblin;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BruceBanner.class, TheIncredibleHulk.class, GrizzlyBears.class, LightningStrike.class,
        KulrathMystic.class, SmaugWickedWorm.class, KalainReclusivePainter.class, WilyGoblin.class,
        SapVitality.class, Nix.class, Counterspell.class, DisdainfulStroke.class, MentalMisstep.class})
class BruceBannerTest extends BaseCardTest {

    @Test
    @DisplayName("Draws X cards and taps at sorcery speed")
    void drawsCards() {
        Permanent bruce = addFrontReady(player1);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        prepareMainPhase();
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, 2, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears", "Grizzly Bears");
        assertThat(bruce.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Transforms Bruce Banner at sorcery speed")
    void transforms() {
        Permanent bruce = addFrontReady(player1);
        prepareMainPhase();
        addHulkMana();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(bruce.isTransformed()).isTrue();
        assertThat(bruce.getCard()).isInstanceOf(TheIncredibleHulk.class);
    }

    @Test
    @DisplayName("Enrage puts a counter on Hulk when he is dealt damage")
    void enragePutsCounterOnHulk() {
        Permanent hulk = addBackReady(player1);
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, hulk.getId());
        resolveAllTriggers();

        assertThat(hulk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("An attacking Hulk untaps and creates another combat after taking damage")
    void attackingHulkGetsAnotherCombat() {
        Permanent hulk = addBackReady(player1);
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 2,
                player2.getId(), 6));
        resolveAllTriggers();

        assertThat(hulk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(hulk.isTapped()).isFalse();
        harness.passUntil(player1, TurnStep.DECLARE_ATTACKERS);
    }

    @Test
    void castsFrontFaceForOneBlueMana() {
        prepareMainPhase();
        harness.setHand(player1, List.of(new BruceBanner()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Bruce Banner").isTransformed()).isFalse();
    }

    @Test
    void castsBackFaceForItsOwnManaCost() {
        prepareMainPhase();
        harness.setHand(player1, List.of(new BruceBanner()));
        addHulkMana();

        harness.castCreature(player1, 0, 1);
        harness.passBothPriorities();

        Permanent hulk = findPermanent(player1, "The Incredible Hulk");
        assertThat(hulk.getCard()).isInstanceOf(TheIncredibleHulk.class);
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, hulk.getId());
        resolveAllTriggers();
        assertThat(hulk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void zeroXStillTapsWithoutDrawing() {
        Permanent bruce = addFrontReady(player1);
        prepareMainPhase();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new BruceBanner()));

        harness.activateAbility(player1, 0, 0, 0, null);
        resolveAllTriggers();

        assertThat(bruce.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    void drawRequiresTwiceTheChosenXInMana() {
        Permanent bruce = addFrontReady(player1);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 2, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bruce.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void bothAbilitiesAreUnavailableOutsideMainPhase() {
        addFrontReady(player1);
        prepareMainPhase();
        addHulkMana();
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void bothAbilitiesRequireAnEmptyStack() {
        Permanent bruce = addFrontReady(player1);
        prepareMainPhase();
        addHulkMana();
        harness.setLibrary(player1, List.of(new BruceBanner()));
        harness.activateAbility(player1, 0, 0, 1, null);
        bruce.untap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        resolveAllTriggers();
    }

    @Test
    void summoningSicknessPreventsDrawingButNotTransformation() {
        Permanent bruce = addFrontReady(player1);
        bruce.setSummoningSick(true);
        prepareMainPhase();
        addHulkMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, null))
                .isInstanceOf(IllegalStateException.class);
        harness.activateAbility(player1, 0, 1, null, null);
        resolveAllTriggers();

        assertThat(bruce.getCard()).isInstanceOf(TheIncredibleHulk.class);
        assertThat(bruce.isSummoningSick()).isTrue();
    }

    @Test
    void transformationPreservesTappedStateAndCounters() {
        Permanent bruce = addFrontReady(player1);
        bruce.tap();
        bruce.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        prepareMainPhase();
        addHulkMana();

        harness.activateAbility(player1, 0, 1, null, null);
        resolveAllTriggers();

        assertThat(bruce.getCard()).isInstanceOf(TheIncredibleHulk.class);
        assertThat(bruce.isTapped()).isTrue();
        assertThat(bruce.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    void nonattackingHulkDoesNotUntapOrGrantCombat() {
        Permanent hulk = addBackReady(player1);
        hulk.tap();
        prepareMainPhase();
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, hulk.getId());
        resolveAllTriggers();

        assertThat(hulk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(hulk.isTapped()).isTrue();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isZero();
    }

    @Test
    void lethalDamageToAttackingHulkStillGrantsCombat() {
        Permanent hulk = addBackReady(player1);
        hulk.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 5);
        hulk.setAttacking(true);
        hulk.tap();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, hulk.getId());
        harness.withAutoStop(TurnStep.END_OF_COMBAT, this::resolveAllTriggers);

        harness.assertNotOnBattlefield(player1, "The Incredible Hulk");
        harness.assertInGraveyard(player1, "Bruce Banner");
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
        harness.passUntil(player1, TurnStep.DECLARE_ATTACKERS);
    }

    @Test
    void simultaneousDamageFromTwoBlockersTriggersEnrageOnce() {
        Permanent hulk = addBackReady(player1);
        Permanent firstBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondBlocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        resolveCombat();
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () -> {
            harness.handleCombatDamageAssigned(player1, 0, Map.of(
                    firstBlocker.getId(), 2,
                    secondBlocker.getId(), 2,
                    player2.getId(), 4));
            resolveAllTriggers();
        });

        assertThat(hulk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(hulk.isTapped()).isFalse();
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
    }

    @Test
    void attackingHulkKilledByCombatDamageStillGrantsCombat() {
        addBackReady(player1);
        Permanent blocker = addBackReady(player2);

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () -> {
            harness.handleCombatDamageAssigned(player1, 0, Map.of(blocker.getId(), 8));
            resolveAllTriggers();
        });

        harness.assertNotOnBattlefield(player1, "The Incredible Hulk");
        harness.assertNotOnBattlefield(player2, "The Incredible Hulk");
        assertThat(PhaseFixtures.addedCombatPhases(gd)).isEqualTo(1);
        harness.passUntil(player1, TurnStep.DECLARE_ATTACKERS);
    }

    @Nested
    @DisplayName("Casting The Incredible Hulk from Bruce Banner")
    class CastingTheBackFace {

        @Test
        @DisplayName("A cast trigger reading mana value sees The Incredible Hulk being cast")
        void castTriggerSeesTheBackFace() {
            Permanent mystic = addCreatureReady(player1, new KulrathMystic());
            int power = gqs.getEffectivePower(gd, mystic);
            prepareMainPhase();
            harness.setHand(player1, List.of(new BruceBanner()));
            addHulkMana();

            harness.castCreature(player1, 0, 1);
            harness.passBothPriorities();

            assertThat(gqs.getEffectivePower(gd, mystic)).isEqualTo(power + 2);
        }

        @Test
        @DisplayName("Treasure mana spent on The Incredible Hulk is seen by a cast trigger")
        void treasureManaIsSeenByCastTrigger() {
            addCreatureReady(player1, new SmaugWickedWorm());
            prepareMainPhase();
            createTreasure();
            sacrificeTreasureFor(ManaColor.RED);
            Card drawn = new GrizzlyBears();
            harness.setLibrary(player1, List.of(drawn));
            harness.setHand(player1, List.of(new BruceBanner()));
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addMana(player1, ManaColor.GREEN, 2);

            harness.castCreature(player1, 0, 1);
            harness.passBothPriorities();

            assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
            assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        }

        @Test
        @DisplayName("The Incredible Hulk enters with a counter for each Treasure mana spent to cast it")
        void treasureManaIsSeenByThePermanent() {
            addCreatureReady(player1, new KalainReclusivePainter());
            prepareMainPhase();
            createTreasure();
            sacrificeTreasureFor(ManaColor.RED);
            harness.setHand(player1, List.of(new BruceBanner()));
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addMana(player1, ManaColor.GREEN, 2);

            harness.castCreature(player1, 0, 1);
            harness.passBothPriorities();

            Permanent hulk = findPermanent(player1, "The Incredible Hulk");
            assertThat(hulk.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Mana spent to cast The Incredible Hulk keeps Nix from countering it")
        void manaSpentIsSeenOnTheStack() {
            prepareMainPhase();
            harness.setHand(player1, List.of(new BruceBanner()));
            addHulkMana();
            harness.castCreature(player1, 0, 1);
            UUID spellId = gd.stack.getLast().getCard().getId();

            harness.setHand(player2, List.of(new Nix()));
            harness.addMana(player2, ManaColor.BLUE, 1);
            harness.passPriority(player1);
            harness.castInstant(player2, 0, spellId);
            harness.passBothPriorities();
            harness.passBothPriorities();

            assertThat(findPermanent(player1, "The Incredible Hulk")).isNotNull();
        }

        @Test
        @DisplayName("The Incredible Hulk spell has its own mana value of 6, so Disdainful Stroke can counter it")
        void spellHasTheBackFacesManaValue() {
            prepareMainPhase();
            BruceBanner bruce = new BruceBanner();
            harness.setHand(player1, List.of(bruce));
            addHulkMana();
            harness.castCreature(player1, 0, 1);

            assertThat(gd.spellManaValueOf(gd.stack.getLast())).isEqualTo(6);
            harness.setHand(player2, List.of(new DisdainfulStroke()));
            harness.addMana(player2, ManaColor.BLUE, 2);
            harness.passPriority(player1);
            harness.castInstant(player2, 0, bruce.getId());
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bruce);
        }

        @Test
        @DisplayName("The Incredible Hulk spell doesn't have Bruce Banner's mana value of 1, so Mental Misstep can't target it")
        void spellDoesNotHaveTheFrontFacesManaValue() {
            prepareMainPhase();
            BruceBanner bruce = new BruceBanner();
            harness.setHand(player1, List.of(bruce));
            addHulkMana();
            harness.castCreature(player1, 0, 1);

            harness.setHand(player2, List.of(new MentalMisstep()));
            harness.addMana(player2, ManaColor.BLUE, 1);
            harness.passPriority(player1);

            assertThatThrownBy(() -> harness.castInstant(player2, 0, bruce.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("A perpetual boost to the Bruce Banner card stays on The Incredible Hulk")
        void perpetualChangeSurvivesOntoTheBackFace() {
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            prepareMainPhase();
            harness.setHand(player1, List.of(new SapVitality(), new BruceBanner()));
            harness.addMana(player1, ManaColor.BLACK, 2);
            harness.castInstant(player1, 0, target.getId());
            harness.passBothPriorities();
            assertThat(gd.interaction.activeInteraction())
                    .isInstanceOf(PendingInteraction.PerpetualPowerToughnessChoice.class);
            harness.handleCardChosen(player1, 0);
            addHulkMana();

            harness.castCreature(player1, 0, 1);
            harness.passBothPriorities();

            Permanent hulk = findPermanent(player1, "The Incredible Hulk");
            assertThat(gqs.getEffectivePower(gd, hulk)).isEqualTo(hulk.getCard().getPower() + 3);
        }

        @Test
        @DisplayName("The Incredible Hulk spell is the Bruce Banner card, which a counterspell puts into the graveyard")
        void spellIsThePhysicalCard() {
            prepareMainPhase();
            BruceBanner bruce = new BruceBanner();
            harness.setHand(player1, List.of(bruce));
            addHulkMana();
            harness.castCreature(player1, 0, 1);

            harness.setHand(player2, List.of(new Counterspell()));
            harness.addMana(player2, ManaColor.BLUE, 2);
            harness.passPriority(player1);
            harness.castInstant(player2, 0, bruce.getId());
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bruce);
        }

        @Test
        @DisplayName("The Incredible Hulk permanent is the Bruce Banner card, which goes to the graveyard when it dies")
        void permanentIsThePhysicalCard() {
            prepareMainPhase();
            BruceBanner bruce = new BruceBanner();
            harness.setHand(player1, List.of(bruce));
            addHulkMana();
            harness.castCreature(player1, 0, 1);
            harness.passBothPriorities();

            Permanent hulk = findPermanent(player1, "The Incredible Hulk");
            assertThat(hulk.getOriginalCard().getId()).isEqualTo(bruce.getId());
            hulk.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 20);
            harness.setHand(player1, List.of(new LightningStrike()));
            harness.addMana(player1, ManaColor.RED, 2);
            harness.castInstant(player1, 0, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player1.getId())).contains(bruce);
        }

        private void createTreasure() {
            harness.setHand(player1, List.of(new WilyGoblin()));
            harness.addMana(player1, ManaColor.RED, 2);
            harness.castCreature(player1, 0);
            resolveAllTriggers();
        }

        private void sacrificeTreasureFor(ManaColor color) {
            Permanent treasure = findPermanent(player1, "Treasure");
            int treasureIndex = gd.playerBattlefields.get(player1.getId()).indexOf(treasure);
            harness.activateAbility(player1, treasureIndex, null, null);
            harness.handleListChoice(player1, color.name());
        }
    }

    private void addHulkMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
    }

    private Permanent addFrontReady(Player player) {
        return addCreatureReady(player, new BruceBanner());
    }

    private Permanent addBackReady(Player player) {
        BruceBanner card = new BruceBanner();
        Permanent permanent = addCreatureReady(player, card);
        permanent.setCard(card.getBackFaceCard());
        permanent.setTransformed(true);
        return permanent;
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
