package com.github.laxika.magicalvibes.service.combat.attack;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.AttackEvent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.cards.a.AngelicArbiter;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.b.Brainwash;
import com.github.laxika.magicalvibes.cards.c.CavernsOfDespair;
import com.github.laxika.magicalvibes.cards.d.DuelingGrounds;
import com.github.laxika.magicalvibes.cards.e.Errantry;
import com.github.laxika.magicalvibes.cards.c.Crawlspace;
import com.github.laxika.magicalvibes.cards.e.EkunduCyclops;
import com.github.laxika.magicalvibes.cards.e.ExaltedDragon;
import com.github.laxika.magicalvibes.cards.f.FearOfMissingOut;
import com.github.laxika.magicalvibes.cards.f.FloodedWoodlands;
import com.github.laxika.magicalvibes.cards.f.FloodtideSerpent;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FormOfTheDragon;
import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HollowWarrior;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.j.JackalFamiliar;
import com.github.laxika.magicalvibes.cards.j.Juggernaut;
import com.github.laxika.magicalvibes.cards.k.KeldonBerserker;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.m.MagneticWeb;
import com.github.laxika.magicalvibes.cards.m.MetallicSliver;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.cards.n.NornsAnnex;
import com.github.laxika.magicalvibes.cards.o.Okk;
import com.github.laxika.magicalvibes.cards.o.OrcishConscripts;
import com.github.laxika.magicalvibes.cards.r.RakingCanopy;
import com.github.laxika.magicalvibes.cards.r.RhysticCave;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.SightlessBrawler;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.SilentArbiter;
import com.github.laxika.magicalvibes.cards.t.TomikOrzhovLawmage;
import com.github.laxika.magicalvibes.cards.t.TroveOfTemptation;
import com.github.laxika.magicalvibes.cards.v.ViashinoBey;
import com.github.laxika.magicalvibes.cards.v.ViashinoWarrior;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.cards.w.WindbornMuse;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

/**
 * Spec for {@link CombatAttackService}, the declare-attackers step itself: which creatures the
 * active player is offered, which of them are flagged as forced, and the declaration-time
 * validation that no single creature's legality can express — the group restrictions ("can't
 * attack alone", "can only attack alone", Okk, Orcish Conscripts), satisfying as many "attacks if
 * able" requirements as possible (CR 508.1d), and the summed cost of a whole declaration.
 *
 * <p>Per-creature legality is not retested here; that is {@link AttackLegalityServiceTest}'s spec,
 * and band validation is {@code BandingMechanicTest}'s. Cards appear only as the cheapest way to
 * reach a rule.
 */
class CombatAttackServiceTest extends BaseCardTest {

    private CombatAttackService service() {
        return harness.getCombatAttackService();
    }

    private int index(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    /** Puts the game in the state {@code declareAttackers} expects: player1 active, declaration open. */
    private void enterDeclareAttackers() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
    }

    /**
     * Submits a declaration through the sub-service rather than {@code gs.declareAttackers}: with
     * nothing to block, the full flow runs combat to completion and clears the very attacking state
     * these tests assert on.
     */
    private CombatResult declare(List<Integer> attackerIndices, Map<Integer, UUID> attackTargets) {
        CombatResult[] result = new CombatResult[1];
        harness.inMutationScope(() ->
                result[0] = service().declareAttackers(gd, player1, attackerIndices, attackTargets, null));
        return result[0];
    }

    private CombatResult declare(List<Integer> attackerIndices) {
        return declare(attackerIndices, null);
    }

    /** Each of {@code attackers} attacking the defending player. */
    private Map<Integer, UUID> attacking(Permanent... attackers) {
        Map<Integer, UUID> declaration = new TreeMap<>();
        for (Permanent attacker : attackers) {
            declaration.put(index(attacker), player2.getId());
        }
        return declaration;
    }

    /** The attackers the service adds to, or makes of, {@code attackers} for the declaration to be accepted. */
    private Map<Integer, UUID> repaired(Permanent... attackers) {
        harness.forceActivePlayer(player1);
        return service().requirementObeyingDeclaration(gd, attacking(attackers));
    }

    private boolean accepts(Permanent... attackers) {
        harness.forceActivePlayer(player1);
        return service().obeysRestrictionsAndRequirements(gd, attacking(attackers));
    }

    @Test
    @CardUsed(com.github.laxika.magicalvibes.cards.t.TotalWar.class)
    void playerAttackSweepUsesTheAttackingPlayerWithoutTargetChoice() {
        harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.t.TotalWar());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        Permanent stayedHome = addCreatureReady(player2, new GrizzlyBears());
        Permanent defender = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player2, List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, this::resolveAllTriggers);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(attacker).doesNotContain(stayedHome);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(defender);
    }

    @Test
    @CardUsed({KeldonBerserker.class, RhysticCave.class})
    @DisplayName("An attack trigger gated by at most zero matching permanents is skipped when not met")
    void skipsAtMostPermanentAttackTriggerWhenConditionIsNotMet() {
        addCreatureReady(player1, new KeldonBerserker());
        harness.addToBattlefield(player1, new RhysticCave());
        enterDeclareAttackers();

        gs.declareAttackers(gd, player1, List.of(0), null, null);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({FearOfMissingOut.class, GrizzlyBears.class, Forest.class, Shock.class,
            LeoninScimitar.class})
    @DisplayName("An unmet intervening-if attack trigger is skipped before target selection")
    void skipsUnmetInterveningIfAttackTriggerBeforeTargetSelection() {
        Permanent fear = addCreatureReady(player1, new FearOfMissingOut());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new Forest(), new Shock(), new LeoninScimitar()));
        enterDeclareAttackers();

        gs.declareAttackers(gd, player1, List.of(index(fear)), null, null);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({RakingCanopy.class, WindDrake.class, GrizzlyBears.class})
    @DisplayName("An \"attacks you\" trigger fires only for an attacker its filter accepts, which is its triggering permanent")
    void attacksYouTriggerJudgesItsFilterOnTheAttacker() {
        harness.addToBattlefield(player2, new RakingCanopy());
        Permanent flyer = addCreatureReady(player1, new WindDrake());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        enterDeclareAttackers();

        gs.declareAttackers(gd, player1, List.of(index(flyer), index(bears)), null, null);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTriggeringPermanentId()).isEqualTo(flyer.getId()));
    }

    @Test
    @CardUsed({JaceBeleren.class, TomikOrzhovLawmage.class, GrizzlyBears.class})
    @DisplayName("A granted per-planeswalker attack limit caps only attacks against that planeswalker")
    void grantedPlaneswalkerLimitCapsAttacksAgainstIt() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        Map<Integer, UUID> bothAtJace = Map.of(index(first), jace.getId(), index(second), jace.getId());
        harness.forceActivePlayer(player1);
        assertThat(service().obeysRestrictionsAndRequirements(gd, bothAtJace)).isTrue();

        harness.addToBattlefield(player2, new TomikOrzhovLawmage());

        assertThat(service().obeysRestrictionsAndRequirements(gd, bothAtJace)).isFalse();
        assertThat(accepts(first, second)).isTrue();
    }

    @Nested
    @DisplayName("Attackers offered to the active player")
    class AttackableCreatures {

        @Test
        @DisplayName("Only creatures that pass the legality gate are offered")
        void onlyLegalAttackersAreOffered() {
            Permanent ready = addCreatureReady(player1, new GrizzlyBears());
            Permanent tapped = addCreatureReady(player1, new ScatheZombies());
            tapped.tap();
            harness.addToBattlefield(player1, new HillGiant());
            harness.addToBattlefield(player1, new Forest());

            assertThat(service().getAttackableCreatureIndices(gd, player1.getId()))
                    .containsExactly(index(ready));
        }

        @Test
        @CardUsed({Juggernaut.class, FormOfTheDragon.class})
        @DisplayName("A must-attack creature with no legal attack target is not offered")
        void mustAttackCreatureWithNoLegalTargetIsNotOffered() {
            addCreatureReady(player1, new Juggernaut());
            harness.addToBattlefield(player2, new FormOfTheDragon());

            assertThat(service().getAttackableCreatureIndices(gd, player1.getId())).isEmpty();

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.clearPriorityPassed();
            harness.inMutationScope(() -> service().handleDeclareAttackersStep(gd));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class))
                    .isNull();
        }

        @Test
        @DisplayName("CR 508.1c: a lone \"can't attack alone\" creature leaves no legal attackers")
        void loneCantAttackAloneCreatureIsNotOffered() {
            Permanent familiar = addCreatureReady(player1, new JackalFamiliar());

            assertThat(service().getAttackableCreatureIndices(gd, player1.getId())).isEmpty();

            Permanent ally = addCreatureReady(player1, new GrizzlyBears());
            assertThat(service().getAttackableCreatureIndices(gd, player1.getId()))
                    .containsExactly(index(familiar), index(ally));
        }

        @Test
        @DisplayName("A player locked out of attacking is offered nothing, however ready their board")
        void lockedOutPlayerIsOfferedNothing() {
            addCreatureReady(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new AngelicArbiter());

            assertThat(service().getAttackableCreatureIndices(gd, player1.getId())).hasSize(1);

            castEarlierThisTurn(gd, player1.getId(), new GrizzlyBears());

            assertThat(service().getAttackableCreatureIndices(gd, player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("Identifies creatures that can only attack alone through an attached Aura")
        void identifiesCanOnlyAttackAloneRestrictionFromAura() {
            Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
            Permanent unrestricted = addCreatureReady(player1, new GrizzlyBears());
            Permanent aura = new Permanent(new Errantry());
            aura.setAttachedTo(enchanted.getId());
            gd.playerBattlefields.get(player1.getId()).add(aura);

            assertThat(accepts(enchanted)).isTrue();
            assertThat(accepts(unrestricted)).isTrue();
            assertThat(accepts(enchanted, unrestricted)).isFalse();
        }

        @Test
        @DisplayName("Identifies a can't-attack-alone restriction through an attached Aura")
        void identifiesCantAttackAloneRestrictionFromAura() {
            Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
            Permanent aura = new Permanent(new SightlessBrawler());
            aura.setAttachedTo(enchanted.getId());
            gd.playerBattlefields.get(player1.getId()).add(aura);

            assertThat(service().getAttackableCreatureIndices(gd, player1.getId()))
                    .isEmpty();

            Permanent unrestricted = addCreatureReady(player1, new GrizzlyBears());
            assertThat(service().getAttackableCreatureIndices(gd, player1.getId()))
                    .containsExactly(index(enchanted), index(unrestricted));
        }
    }

    @Nested
    @DisplayName("Creatures flagged as forced to attack")
    class MustAttackCreatures {

        @Test
        @DisplayName("Only creatures carrying a requirement are flagged")
        void onlyCreaturesWithARequirementAreFlagged() {
            addCreatureReady(player1, new GrizzlyBears());
            Permanent berserkers = addCreatureReady(player1, new BerserkersOfBloodRidge());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable))
                    .containsExactly(index(berserkers));
        }

        @Test
        @CardUsed({BerserkersOfBloodRidge.class, DuelingGrounds.class})
        @DisplayName("CR 508.1d: under a one-attacker limit only one of two forced creatures is flagged, and it may attack alone")
        void attackerLimitLetsOnlyOneForcedCreatureAttack() {
            harness.addToBattlefield(player2, new DuelingGrounds());
            Permanent first = addCreatureReady(player1, new BerserkersOfBloodRidge());
            Permanent second = addCreatureReady(player1, new BerserkersOfBloodRidge());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable))
                    .hasSize(1)
                    .isSubsetOf(index(first), index(second));

            enterDeclareAttackers();

            assertThatCode(() -> declare(List.of(index(second)))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("A forced creature that cannot satisfy its group restriction may stay home")
        @CardUsed(OrcishConscripts.class)
        void forcedRestrictedCreatureMayStayHomeWhenNoLegalDeclarationIncludesIt() {
            Permanent conscripts = addCreatureReady(player1, new OrcishConscripts());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new MustAttackEffect(), conscripts.getId(), Duration.UNTIL_END_OF_TURN));

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable)).isEmpty();

            enterDeclareAttackers();

            assertThatCode(() -> declare(List.of())).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("CR 508.1d: a forced creature that can't attack alone is flagged when unforced creatures can join it")
        @CardUsed({OrcishConscripts.class, GrizzlyBears.class})
        void forcedRestrictedCreatureIsFlaggedWhenUnforcedCreaturesCanJoinIt() {
            Permanent conscripts = addCreatureReady(player1, new OrcishConscripts());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new MustAttackEffect(), conscripts.getId(), Duration.UNTIL_END_OF_TURN));
            addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new GrizzlyBears());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable))
                    .containsExactly(index(conscripts));

            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Orcish Conscripts must attack this combat");
        }

        @Test
        @DisplayName("CR 508.1d: an unforced creature must join a forced one when attacking alone would be an odd number")
        @CardUsed({com.github.laxika.magicalvibes.cards.r.RuleWithAnEvenHand.class, BerserkersOfBloodRidge.class,
                GrizzlyBears.class})
        void evenAttackerCountRestrictionNeedsAnUnforcedCompanion() {
            gd.playerCommandZones.get(player1.getId()).add(new com.github.laxika.magicalvibes.cards.r.RuleWithAnEvenHand());
            Permanent berserkers = addCreatureReady(player1, new BerserkersOfBloodRidge());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable))
                    .containsExactly(index(berserkers));

            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("must attack this combat");
            assertThatCode(() -> declare(List.of(index(berserkers), index(bears)))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("CR 508.1d: under Crawlspace only two of many forced creatures are flagged, and two must attack")
        @CardUsed({Crawlspace.class, BerserkersOfBloodRidge.class})
        void attackerCapAmongManyForcedCreatures() {
            harness.addToBattlefield(player2, new Crawlspace());
            List<Permanent> berserkers = new java.util.ArrayList<>();
            for (int i = 0; i < 40; i++) {
                berserkers.add(addCreatureReady(player1, new BerserkersOfBloodRidge()));
            }

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable)).hasSize(2);

            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(berserkers.getFirst())), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("must attack this combat");
            assertThatCode(() -> declare(List.of(index(berserkers.get(7)), index(berserkers.get(31)))))
                    .doesNotThrowAnyException();
        }

        @Test
        @CardUsed({BerserkersOfBloodRidge.class, Errantry.class})
        @DisplayName("CR 508.1d: two forced creatures attacking together beat a forced creature that can only attack alone")
        void forcedCreaturesTogetherBeatOneThatCanOnlyAttackAlone() {
            Permanent loner = addCreatureReady(player1, new BerserkersOfBloodRidge());
            harness.addToBattlefieldAndReturn(player1, new Errantry()).setAttachedTo(loner.getId());
            Permanent first = addCreatureReady(player1, new BerserkersOfBloodRidge());
            Permanent second = addCreatureReady(player1, new BerserkersOfBloodRidge());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable))
                    .containsExactlyInAnyOrder(index(first), index(second));

            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(loner)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("must attack this combat");
            assertThatCode(() -> declare(List.of(index(first), index(second)))).doesNotThrowAnyException();
        }

        @Test
        @CardUsed({Okk.class, HillGiant.class, com.github.laxika.magicalvibes.cards.c.CrawWurm.class})
        @DisplayName("CR 508.1d: a forced creature that needs a greater-power attacker beside it brings the one with greater power")
        void forcedGreaterPowerRestrictedCreatureBringsAGreaterPowerCompanion() {
            Permanent okk = addCreatureReady(player1, new Okk());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new MustAttackEffect(), okk.getId(), Duration.UNTIL_END_OF_TURN));
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent wurm = addCreatureReady(player1, new com.github.laxika.magicalvibes.cards.c.CrawWurm());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable)).containsExactly(index(okk));

            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("must attack this combat");
            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(okk), index(giant)), null, null))
                    .isInstanceOf(IllegalStateException.class);
            assertThatCode(() -> declare(List.of(index(okk), index(wurm)))).doesNotThrowAnyException();
        }

        @Test
        @CardUsed({Crawlspace.class, GideonJura.class, BerserkersOfBloodRidge.class})
        @DisplayName("CR 508.1d: forced creatures Crawlspace keeps off its controller attack a planeswalker instead")
        void forcedCreaturesBeyondAPlayerCapAttackAPlaneswalker() {
            harness.addToBattlefield(player2, new Crawlspace());
            Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonJura());
            gideon.setCounterCount(CounterType.LOYALTY, 6);
            List<Permanent> berserkers = new java.util.ArrayList<>();
            for (int i = 0; i < 4; i++) {
                berserkers.add(addCreatureReady(player1, new BerserkersOfBloodRidge()));
            }

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            Map<Integer, UUID> required = service().getRequiredAttackTargets(gd, player1.getId(), attackable);
            assertThat(required).hasSize(4);
            assertThat(required.values()).filteredOn(player2.getId()::equals).hasSizeLessThanOrEqualTo(2);

            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(berserkers.get(0)), index(berserkers.get(1))), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("must attack this combat");
        }

        @Test
        @CardUsed({GideonJura.class, com.github.laxika.magicalvibes.cards.a.AjaniGoldmane.class,
                BerserkersOfBloodRidge.class})
        @DisplayName("CR 508.1d: a limit on a player and one planeswalker together lets only one forced creature attack them")
        void limitOnSomeTargetsLetsOnlyOneForcedCreatureAttackThem() {
            Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonJura());
            gideon.setCounterCount(CounterType.LOYALTY, 6);
            Permanent ajani = harness.addToBattlefieldAndReturn(player2,
                    new com.github.laxika.magicalvibes.cards.a.AjaniGoldmane());
            ajani.setCounterCount(CounterType.LOYALTY, 4);
            addLimit(new RandomAttackBoard.OneAttackerOn(java.util.Set.of(player2.getId(), gideon.getId())));
            addLimit(new RandomAttackBoard.OneAttackerOn(java.util.Set.of(ajani.getId())));
            List<Permanent> berserkers = new java.util.ArrayList<>();
            for (int i = 0; i < 3; i++) {
                berserkers.add(addCreatureReady(player1, new BerserkersOfBloodRidge()));
            }

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            Map<Integer, UUID> required = service().getRequiredAttackTargets(gd, player1.getId(), attackable);
            assertThat(required).hasSize(2);
            assertThat(required.values()).containsOnlyOnce(ajani.getId());

            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(berserkers.get(0))),
                    Map.of(index(berserkers.get(0)), ajani.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("must attack this combat");
            assertThatCode(() -> declare(List.of(index(berserkers.get(0)), index(berserkers.get(1))),
                    Map.of(index(berserkers.get(0)), ajani.getId(), index(berserkers.get(1)), gideon.getId())))
                    .doesNotThrowAnyException();
        }

        @Test
        @CardUsed(OrcishConscripts.class)
        @DisplayName("CR 508.1d: twenty forced creatures that each need two other attackers all attack")
        void manyForcedCreaturesNeedingCompanionsAllAttack() {
            List<Permanent> conscripts = new java.util.ArrayList<>();
            for (int i = 0; i < 20; i++) {
                Permanent creature = addCreatureReady(player1, new OrcishConscripts());
                gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                        new MustAttackEffect(), creature.getId(), Duration.UNTIL_END_OF_TURN));
                conscripts.add(creature);
            }

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable))
                    .containsExactlyInAnyOrderElementsOf(conscripts.stream().map(creature -> index(creature)).toList());
        }

        @Test
        @CardUsed({BerserkersOfBloodRidge.class, WindbornMuse.class})
        @DisplayName("CR 508.1d: an attack tax suspends every requirement, since the cost is optional")
        void anAttackTaxSuspendsEveryRequirement() {
            addCreatureReady(player1, new BerserkersOfBloodRidge());
            harness.addToBattlefield(player2, new WindbornMuse());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(attackable).hasSize(1);
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable)).isEmpty();
        }

        @Test
        @CardUsed({EkunduCyclops.class, ViashinoWarrior.class})
        @DisplayName("Conditional attack requirements follow the selected attacker group")
        void conditionalRequirementFollowsSelectedAttackerGroup() {
            Permanent cyclops = addCreatureReady(player1, new EkunduCyclops());
            Permanent ally = addCreatureReady(player1, new ViashinoWarrior());

            assertThat(accepts(ally)).isFalse();
            assertThat(repaired(ally)).isEqualTo(attacking(ally, cyclops));
            assertThat(accepts(cyclops)).isTrue();
            assertThat(accepts()).isTrue();
        }

        @Test
        @CardUsed({MagneticWeb.class, MetallicSliver.class})
        @DisplayName("Counter-bearer requirements follow the selected attacker group")
        void counterBearerRequirementFollowsSelectedAttackerGroup() {
            harness.addToBattlefield(player1, new MagneticWeb());
            Permanent first = addCreatureReady(player1, new MetallicSliver());
            Permanent second = addCreatureReady(player1, new MetallicSliver());
            Permanent unrelated = addCreatureReady(player1, new MetallicSliver());
            first.setCounterCount(CounterType.MAGNET, 1);
            second.setCounterCount(CounterType.MAGNET, 1);

            assertThat(accepts(first)).isFalse();
            assertThat(repaired(first)).isEqualTo(attacking(first, second));
            assertThat(accepts(unrelated)).isTrue();
        }

        @Test
        @CardUsed({SilentArbiter.class, EkunduCyclops.class, ViashinoWarrior.class})
        @DisplayName("CR 508.1d: a conditional requirement adds no attacker once no more creatures may attack")
        void conditionalRequirementRespectsAttackerCap() {
            harness.addToBattlefield(player2, new SilentArbiter());
            addCreatureReady(player1, new EkunduCyclops());
            Permanent ally = addCreatureReady(player1, new ViashinoWarrior());

            assertThat(accepts(ally)).isTrue();
        }

        @Test
        @CardUsed({CavernsOfDespair.class, ViashinoBey.class, ViashinoWarrior.class})
        @DisplayName("CR 508.1d: a conditional requirement adds attackers only until the attacker cap is reached")
        void conditionalRequirementFillsUpToAttackerCap() {
            harness.addToBattlefield(player2, new CavernsOfDespair());
            Permanent bey = addCreatureReady(player1, new ViashinoBey());
            Permanent first = addCreatureReady(player1, new ViashinoWarrior());
            Permanent second = addCreatureReady(player1, new ViashinoWarrior());

            assertThat(accepts(bey)).isFalse();
            assertThat(repaired(bey)).isEqualTo(attacking(bey, first));
            assertThat(accepts(bey, second)).isTrue();
        }

        @Test
        @CardUsed({ViashinoBey.class, GrizzlyBears.class, Errantry.class})
        @DisplayName("CR 508.1d: a conditional requirement doesn't add a creature that can only attack alone")
        void conditionalRequirementSkipsCreatureThatCanOnlyAttackAlone() {
            Permanent bey = addCreatureReady(player1, new ViashinoBey());
            Permanent loner = addCreatureReady(player1, new GrizzlyBears());
            Permanent aura = harness.addToBattlefieldAndReturn(player1, new Errantry());
            aura.setAttachedTo(loner.getId());
            Permanent ally = addCreatureReady(player1, new GrizzlyBears());

            assertThat(accepts(bey)).isFalse();
            assertThat(repaired(bey)).isEqualTo(attacking(bey, ally));
        }

        @Test
        @CardUsed({Crawlspace.class, GideonJura.class, EkunduCyclops.class, GrizzlyBears.class})
        @DisplayName("CR 508.1d: a conditional requirement counts only the attackers attacking Crawlspace's controller")
        void conditionalRequirementCountsPlayerScopedCapByAttackTarget() {
            harness.addToBattlefield(player2, new Crawlspace());
            Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonJura());
            gideon.setCounterCount(CounterType.LOYALTY, 6);
            Permanent cyclops = addCreatureReady(player1, new EkunduCyclops());
            Permanent atGideon = addCreatureReady(player1, new GrizzlyBears());
            Permanent atPlayer = addCreatureReady(player1, new GrizzlyBears());

            assertThat(repaired(atGideon, atPlayer)).isEqualTo(Map.of(index(cyclops), gideon.getId(),
                    index(atGideon), player2.getId(), index(atPlayer), player2.getId()));
            assertThat(service().requirementObeyingDeclaration(gd, Map.of(index(atGideon), gideon.getId(),
                    index(atPlayer), player2.getId()))).isEqualTo(Map.of(index(cyclops), player2.getId(),
                    index(atGideon), gideon.getId(), index(atPlayer), player2.getId()));
        }

        @Test
        @CardUsed({ViashinoBey.class, HollowWarrior.class, GrizzlyBears.class})
        @DisplayName("CR 508.1d: a conditional requirement doesn't add a creature with a non-mana attack cost")
        void conditionalRequirementSkipsCreatureWithNonManaAttackCost() {
            Permanent bey = addCreatureReady(player1, new ViashinoBey());
            addCreatureReady(player1, new HollowWarrior());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            assertThat(repaired(bey)).isEqualTo(attacking(bey, bears));
        }

        @Test
        @CardUsed({ViashinoBey.class, HollowWarrior.class, GrizzlyBears.class})
        @DisplayName("CR 508.1d: Viashino Bey may attack without the creature whose attack would cost a tapped creature")
        void conditionalRequirementDoesNotDemandANonManaAttackCost() {
            Permanent bey = addCreatureReady(player1, new ViashinoBey());
            Permanent warrior = addCreatureReady(player1, new HollowWarrior());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            enterDeclareAttackers();

            declare(List.of(index(bey), index(bears)));

            assertThat(bey.isAttacking()).isTrue();
            assertThat(bears.isAttacking()).isTrue();
            assertThat(warrior.isAttacking()).isFalse();
        }

        @Test
        @CardUsed({GideonJura.class, GrizzlyBears.class, BerserkersOfBloodRidge.class})
        @DisplayName("CR 508.1d: a requirement naming a planeswalker maps its creature to that planeswalker")
        void requiredAttackTargetIsThePlaneswalkerTheRequirementNames() {
            Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonJura());
            gideon.setCounterCount(CounterType.LOYALTY, 6);
            Permanent bear = addCreatureReady(player1, new GrizzlyBears());
            Permanent berserkers = addCreatureReady(player1, new BerserkersOfBloodRidge());
            FloatingCombatRules.taunt(gd, player2.getId(), player1.getId(), gideon.getId());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());

            assertThat(service().getRequiredAttackTargets(gd, player1.getId(), attackable))
                    .containsEntry(index(bear), gideon.getId())
                    .containsEntry(index(berserkers), gideon.getId())
                    .hasSize(2);
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable))
                    .containsExactly(index(bear), index(berserkers));
        }

        @Test
        @CardUsed({NornsAnnex.class, BerserkersOfBloodRidge.class, EkunduCyclops.class, InvasionOfZendikar.class})
        @DisplayName("CR 508.1d: attack requirements still count for a battle a Phyrexian attack tax doesn't cover")
        void aPhyrexianAttackTaxLeavesRequirementsAnUntaxedBattleObeys() {
            harness.addToBattlefield(player2, new NornsAnnex());
            Permanent berserkers = addCreatureReady(player1, new BerserkersOfBloodRidge());
            Permanent cyclops = addCreatureReady(player1, new EkunduCyclops());
            Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfZendikar());
            battle.setProtectorPlayerId(player2.getId());
            battle.setCounterCount(CounterType.DEFENSE, 3);

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());

            assertThat(service().getRequiredAttackTargets(gd, player1.getId(), attackable))
                    .containsExactly(Map.entry(index(berserkers), battle.getId()));
            assertThat(repaired(berserkers)).isEqualTo(Map.of(index(berserkers), player2.getId(),
                    index(cyclops), battle.getId()));
        }

        @Test
        @DisplayName("CR 508.1d: a Phyrexian attack tax suspends every requirement too")
        void aPhyrexianAttackTaxSuspendsEveryRequirement() {
            addCreatureReady(player1, new BerserkersOfBloodRidge());
            harness.addToBattlefield(player2, new NornsAnnex());

            List<Integer> attackable = service().getAttackableCreatureIndices(gd, player1.getId());
            assertThat(service().getMustAttackIndices(gd, player1.getId(), attackable)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Declare-attackers step")
    class DeclareAttackersStep {

        private void handleStep() {
            harness.inMutationScope(() -> service().handleDeclareAttackersStep(gd));
        }

        @Test
        @DisplayName("With no legal attacker the step is skipped without asking the active player")
        void noLegalAttackerSkipsTheStep() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);

            handleStep();

            assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        }

        @Test
        @DisplayName("The opened declaration carries the attackers, the forced ones and the targets")
        void openedDeclarationCarriesTheChoices() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent berserkers = addCreatureReady(player1, new BerserkersOfBloodRidge());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);

            handleStep();

            PendingInteraction.AttackerDeclaration declaration =
                    gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
            assertThat(declaration).isNotNull();
            assertThat(declaration.activePlayerId()).isEqualTo(player1.getId());
            assertThat(declaration.attackerIndices()).containsExactly(index(bears), index(berserkers));
            assertThat(declaration.mustAttackIndices()).containsExactly(index(berserkers));
            assertThat(declaration.availableTargets())
                    .anyMatch(target -> target.id().equals(player2.getId()));
            assertThat(declaration.taxPerCreature()).isZero();
            assertThat(declaration.mustAttackWithAtLeastOne()).isFalse();
        }

        @Test
        @CardUsed({GrizzlyBears.class, WindbornMuse.class, TroveOfTemptation.class})
        @DisplayName("The declaration reports the attack tax and the forced-attack demand")
        void openedDeclarationCarriesTheTaxAndTheDemand() {
            addCreatureReady(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new WindbornMuse());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);

            handleStep();

            assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)
                    .taxPerCreature()).isEqualTo(2);

            // Trove of Temptation forces an attack, but only while no tax makes attacking optional.
            gd.playerBattlefields.get(player2.getId()).clear();
            harness.addToBattlefield(player2, new TroveOfTemptation());
            handleStep();

            PendingInteraction.AttackerDeclaration declaration =
                    gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
            assertThat(declaration.taxPerCreature()).isZero();
            assertThat(declaration.mustAttackWithAtLeastOne()).isTrue();
        }
    }

    @Nested
    @DisplayName("Declaration validation")
    class DeclarationValidation {

        @Test
        @DisplayName("Declaring outside the attacker-declaration interaction is rejected")
        void declaringWithoutAPendingDeclarationIsRejected() {
            addCreatureReady(player1, new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_ATTACKERS);
            harness.clearPriorityPassed();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(0), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not awaiting attacker declaration");
        }

        @Test
        @DisplayName("Only the active player may declare attackers")
        void onlyTheActivePlayerMayDeclareAttackers() {
            addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player2, new GrizzlyBears());
            enterDeclareAttackers();

            assertThatThrownBy(() -> harness.inMutationScope(() ->
                    service().declareAttackers(gd, player2, List.of(0), null, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Only the active player can declare attackers");
        }

        @Test
        @DisplayName("The same creature may not be declared twice")
        void duplicateAttackerIndicesAreRejected() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new HillGiant());
            enterDeclareAttackers();

            int bearsIdx = index(bears);
            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(bearsIdx, bearsIdx), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Duplicate attacker indices");
        }

        @Test
        @DisplayName("A creature that can't attack at all is rejected as an attacker index")
        void ineligibleAttackerIndexIsRejected() {
            Permanent tapped = addCreatureReady(player1, new GrizzlyBears());
            tapped.tap();
            addCreatureReady(player1, new HillGiant());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(tapped)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid attacker index");
        }

        @Test
        @DisplayName("CR 508.1c: a \"can't attack alone\" creature needs a companion in the declaration")
        void cantAttackAloneCreatureNeedsACompanion() {
            Permanent familiar = addCreatureReady(player1, new JackalFamiliar());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(familiar)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can't attack alone");

            assertThatCode(() -> declare(List.of(index(familiar), index(bears))))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("\"Can only attack alone\" rejects a declaration that brings company")
        void canOnlyAttackAloneCreatureMayNotBringCompany() {
            // Errantry: the enchanted creature can only attack alone.
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent errantry = harness.addToBattlefieldAndReturn(player1, new Errantry());
            errantry.setAttachedTo(bears.getId());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bears), index(giant)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can only attack alone");

            assertThatCode(() -> declare(List.of(index(bears)))).doesNotThrowAnyException();
        }

        @Test
        @CardUsed(Okk.class)
        void greaterPowerRestrictionEndsWithPrintedAbilities() {
            Permanent okk = addCreatureReady(player1, new Okk());
            PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, okk);
            enterDeclareAttackers();

            declare(List.of(index(okk)));

            assertThat(okk.isAttacking()).isTrue();
        }

        @Test
        @CardUsed({Okk.class, HillGiant.class, ShivanDragon.class})
        @DisplayName("CR 508.1a: Okk needs a strictly greater-power attacker beside it")
        void greaterPowerRestrictionNeedsABiggerAttacker() {
            // Okk is 4/4; Hill Giant (3/3) is not enough, Shivan Dragon (5/5) is.
            Permanent okk = addCreatureReady(player1, new Okk());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent dragon = addCreatureReady(player1, new ShivanDragon());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(okk), index(giant)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("a creature with greater power also attacks");

            assertThatCode(() -> declare(List.of(index(okk), index(dragon)))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("CR 508.1c: Orcish Conscripts needs the required number of other attackers")
        @CardUsed({OrcishConscripts.class, GrizzlyBears.class, HillGiant.class})
        void countRestrictionNeedsEnoughOtherAttackers() {
            // Orcish Conscripts can't attack unless at least two other creatures attack.
            Permanent conscripts = addCreatureReady(player1, new OrcishConscripts());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(conscripts), index(bears)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("at least 2 other creatures attack");

            assertThatCode(() -> declare(List.of(index(conscripts), index(bears), index(giant))))
                    .doesNotThrowAnyException();
        }

        @Test
        @CardUsed({GrizzlyBears.class, EkunduCyclops.class, ViashinoBey.class, OrcishConscripts.class,
                JackalFamiliar.class, HollowWarrior.class, SilentArbiter.class, CavernsOfDespair.class,
                Crawlspace.class, Errantry.class, Brainwash.class, GideonJura.class, MagneticWeb.class,
                TroveOfTemptation.class})
        @DisplayName("CR 508.1c, 508.1d: on random small boards exactly the declarations obeying the most requirements within the restrictions are accepted")
        void acceptsExactlyTheDeclarationsObeyingTheMostRequirements() {
            harness.forceActivePlayer(player1);
            RandomAttackBoard.assertJudgedAsCounted(service(), harness, gd, player1, player2, 0, 200);
        }

        @Test
        @DisplayName("CR 508.1d: a declaration must satisfy as many attack requirements as it can")
        void asManyAttackRequirementsAsPossibleMustBeSatisfied() {
            Permanent berserkers = addCreatureReady(player1, new BerserkersOfBloodRidge());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            enterDeclareAttackers();

            // Attacking with the unconstrained creature alone leaves the forced one at home.
            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bears)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Berserkers of Blood Ridge must attack this combat");

            assertThatCode(() -> declare(List.of(index(berserkers)))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("\"Must attack with at least one creature\" rejects an empty declaration")
        void mustAttackWithAtLeastOneCreature() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new TroveOfTemptation());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Must attack with at least one creature");

            assertThatCode(() -> declare(List.of(index(bears)))).doesNotThrowAnyException();
        }

        @Test
        @CardUsed({OrcishConscripts.class, TroveOfTemptation.class})
        @DisplayName("CR 508.1c, 508.1d: \"must attack with at least one creature\" asks nothing of creatures whose restrictions let none attack")
        void mustAttackWithAtLeastOneCreatureWhenNoneCan() {
            addCreatureReady(player1, new OrcishConscripts());
            addCreatureReady(player1, new OrcishConscripts());
            harness.addToBattlefield(player2, new TroveOfTemptation());
            enterDeclareAttackers();

            assertThat(service().isOpponentForcedToAttack(gd, player1.getId())).isFalse();
            assertThatCode(() -> declare(List.of())).doesNotThrowAnyException();
        }

        @Test
        @CardUsed({ViashinoBey.class, OrcishConscripts.class})
        @DisplayName("CR 508.1d: creatures that can attack only beside each other all attack beside Viashino Bey")
        void creaturesNeedingEachOtherAttackTogether() {
            Permanent bey = addCreatureReady(player1, new ViashinoBey());
            Permanent first = addCreatureReady(player1, new OrcishConscripts());
            Permanent second = addCreatureReady(player1, new OrcishConscripts());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bey)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Orcish Conscripts must also attack if able beside the declared attackers");
            assertThatCode(() -> declare(List.of(index(bey), index(first), index(second)))).doesNotThrowAnyException();
        }

        @Test
        @CardUsed({HollowWarrior.class, EkunduCyclops.class})
        @DisplayName("CR 508.1d: a creature another attacker must tap for its cost isn't made to attack beside it")
        void creatureTappedForAnAttackCostStaysHome() {
            Permanent warrior = addCreatureReady(player1, new HollowWarrior());
            addCreatureReady(player1, new EkunduCyclops());

            assertThat(accepts(warrior)).isTrue();
        }

        @Test
        @CardUsed({BerserkersOfBloodRidge.class, Brainwash.class})
        @DisplayName("CR 508.1d: paying for one required attacker doesn't excuse another that attacks for free")
        void payingForAnAttackerDoesNotExcuseAFreeOne() {
            Permanent taxed = addCreatureReady(player1, new BerserkersOfBloodRidge());
            Permanent free = addCreatureReady(player1, new BerserkersOfBloodRidge());
            harness.addToBattlefieldAndReturn(player2, new Brainwash()).setAttachedTo(taxed.getId());
            harness.addMana(player1, ManaColor.RED, 3);

            assertThat(accepts(taxed)).isFalse();
            assertThat(accepts(free)).isTrue();
            assertThat(accepts(taxed, free)).isTrue();
        }

        @Test
        @CardUsed({GrizzlyBears.class, InvasionOfZendikar.class, TroveOfTemptation.class})
        @DisplayName("CR 508.1d: requirements of different kinds that can't both be obeyed leave the player the choice")
        void conflictingRequirementsOfDifferentKindsLeaveTheChoice() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfZendikar());
            battle.setProtectorPlayerId(player2.getId());
            battle.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.DEFENSE, 3);
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    MustAttackEffect.target(battle.getId()), bears.getId(), Duration.UNTIL_END_OF_TURN));
            harness.addToBattlefield(player2, new TroveOfTemptation());

            assertThat(accepts()).isFalse();
            assertThat(accepts(bears)).isTrue();
            assertThat(service().obeysRestrictionsAndRequirements(gd, Map.of(index(bears), battle.getId()))).isTrue();
        }

        @Test
        @CardUsed({GrizzlyBears.class, GideonJura.class, com.github.laxika.magicalvibes.cards.m.MasterWarcraft.class})
        @DisplayName("A player choosing another's attackers is held only to attacks on the defending player")
        void chooserOfAttackersIsHeldToAttacksOnTheDefendingPlayer() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonJura());
            gideon.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 6);
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    MustAttackEffect.target(gideon.getId()), bears.getId(), Duration.UNTIL_END_OF_TURN));
            assertThat(accepts(bears)).isFalse();

            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new com.github.laxika.magicalvibes.cards.m.MasterWarcraft()));
            harness.addMana(player2, ManaColor.RED, 4);
            harness.castAndResolveInstant(player2, 0);
            assertThat(accepts(bears)).isTrue();
        }

        @Test
        @DisplayName("An attack target that is neither the defender nor an attackable permanent is rejected")
        void anIllegalAttackTargetIsRejected() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bears)),
                    Map.of(index(bears), UUID.randomUUID())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid attack target for attacker at index");
        }

        @Test
        @CardUsed(com.github.laxika.magicalvibes.cards.j.JaceBeleren.class)
        @DisplayName("A creature forced to attack a specific player may not be pointed elsewhere")
        void aForcedAttackTargetIsEnforced() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent planeswalker = harness.addToBattlefieldAndReturn(player2,
                    new com.github.laxika.magicalvibes.cards.j.JaceBeleren());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    MustAttackEffect.target(player2.getId()), bears.getId(), Duration.UNTIL_END_OF_TURN));
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bears)),
                    Map.of(index(bears), planeswalker.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Grizzly Bears must attack " + player2.getUsername());

            assertThatCode(() -> declare(List.of(index(bears)))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Two requirements to attack different players are each obeyed by attacking either one")
        void requirementsNamingDifferentPlayersAreWeighed() {
            var player3 = harness.addOpponent("Player3");
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    MustAttackEffect.target(player2.getId()), bears.getId(), Duration.UNTIL_END_OF_TURN));
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    MustAttackEffect.target(player3.getId()), bears.getId(), Duration.UNTIL_END_OF_TURN));
            enterDeclareAttackers();

            assertThatCode(() -> declare(List.of(index(bears)), Map.of(index(bears), player2.getId())))
                    .doesNotThrowAnyException();
            assertThat(bears.getAttackTarget()).isEqualTo(player2.getId());
        }

        @Test
        @CardUsed({GrizzlyBears.class, WindDrake.class, FormOfTheDragon.class})
        @DisplayName("A defender-scoped restriction excludes the barred creature from declaration choices")
        void defenderScopedRestrictionExcludesBarredCreature() {
            // Form of the Dragon: "Creatures without flying can't attack you."
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent drake = addCreatureReady(player1, new WindDrake());
            harness.addToBattlefield(player2, new FormOfTheDragon());
            enterDeclareAttackers();

            assertThat(service().getAttackableCreatureIndices(gd, player1.getId()))
                    .containsExactly(index(drake));
            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bears), index(drake)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid attacker index");

            assertThatCode(() -> declare(List.of(index(drake)))).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("Attack costs")
    class AttackTax {

        @Test
        @CardUsed({GrizzlyBears.class, HillGiant.class, WindbornMuse.class})
        @DisplayName("The tax is summed across the whole declaration and must be payable as one total")
        void taxIsSummedAcrossTheWholeDeclaration() {
            // Windborn Muse: creatures can't attack you unless their controller pays {2} for each.
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            harness.addToBattlefield(player2, new WindbornMuse());
            enterDeclareAttackers();

            List<Integer> both = List.of(index(bears), index(giant));

            // Enough for one attacker but not for two — and the failed attempt spends nothing.
            harness.addMana(player1, ManaColor.RED, 3);
            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, both, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana to pay attack tax (4 required)");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);

            harness.addMana(player1, ManaColor.RED, 1);
            harness.beginAttackerDeclarationInput();
            assertThatCode(() -> declare(both)).doesNotThrowAnyException();

            assertThat(bears.isAttacking()).isTrue();
            assertThat(giant.isAttacking()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("A per-creature aura tax is added on top of the board-wide one")
        @CardUsed({Brainwash.class, GrizzlyBears.class, HillGiant.class, WindbornMuse.class})
        void perCreatureAuraTaxAddsToTheBoardWideTax() {
            // Brainwash: the enchanted creature can't attack unless its controller pays {3}.
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent brainwash = harness.addToBattlefieldAndReturn(player2, new Brainwash());
            brainwash.setAttachedTo(bears.getId());
            harness.addToBattlefield(player2, new WindbornMuse());
            enterDeclareAttackers();

            // {2} per attacker for the Muse, plus {3} for the one enchanted creature.
            harness.addMana(player1, ManaColor.RED, 6);
            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bears), index(giant)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("(7 required)");

            // The unenchanted creature alone owes only the Muse's {2}.
            harness.beginAttackerDeclarationInput();
            assertThatCode(() -> declare(List.of(index(giant)))).doesNotThrowAnyException();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(4);
        }

        @Test
        @DisplayName("CR 119.4: an unpayable Phyrexian tax leaves the mana pool untouched")
        void phyrexianTaxIsValidatedBeforeAnyManaIsSpent() {
            // Norn's Annex: creatures can't attack you unless their controller pays {W/P} for each.
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new NornsAnnex());
            harness.addMana(player1, ManaColor.RED, 2);
            harness.setLife(player1, 1);
            enterDeclareAttackers();

            assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(index(bears)), null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough life to pay Phyrexian attack tax (2 required)");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
            assertThat(bears.isAttacking()).isFalse();
        }

        @Test
        @DisplayName("A Phyrexian tax is paid with the named colour when the pool holds it, life otherwise")
        void phyrexianTaxPrefersManaOverLife() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new NornsAnnex());
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.setLife(player1, 20);
            enterDeclareAttackers();

            declare(List.of(index(bears)));

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            harness.assertLife(player1, 20);
        }
    }

    @Test
    @DisplayName("An accepted declaration marks and taps the attackers, clears the prompt and logs once")
    void acceptedDeclarationMarksAndTapsTheAttackers() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent angel = addCreatureReady(player1, new SerraAngel());
        Permanent bystander = addCreatureReady(player1, new HillGiant());
        enterDeclareAttackers();

        assertThat(declare(List.of(index(bears), index(angel)))).isEqualTo(CombatResult.AUTO_PASS_ONLY);

        assertThat(bears.isAttacking()).isTrue();
        assertThat(bears.isAttackedOrBlockedSinceLastUpkeep()).isTrue();
        assertThat(bears.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(bears.isTapped()).isTrue();
        // CR 702.20b: vigilance means attacking doesn't cause the creature to tap.
        assertThat(angel.isAttacking()).isTrue();
        assertThat(angel.isAttackedOrBlockedSinceLastUpkeep()).isTrue();
        assertThat(angel.isTapped()).isFalse();
        assertThat(bystander.isAttacking()).isFalse();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        assertThat(gameLogContains("declares 2 attackers.")).isTrue();
        assertThat(service().getAttackingCreatureIndices(gd, player1.getId()))
                .containsExactly(index(bears), index(angel));
    }

    @Test
    @DisplayName("An empty declaration is accepted and attacks with nothing")
    void emptyDeclarationIsAccepted() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        enterDeclareAttackers();

        assertThat(declare(List.of())).isEqualTo(CombatResult.AUTO_PASS_ONLY);

        assertThat(bears.isAttacking()).isFalse();
        assertThat(bears.isTapped()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class)).isNull();
        assertThat(gameLogContains("declares no attackers.")).isTrue();
    }

    @Nested
    @DisplayName("Non-mana attack costs")
    class NonManaAttackCosts {

        @Test
        @CardUsed({HollowWarrior.class, FloodtideSerpent.class, GloriousAnthem.class})
        @DisplayName("The tap and return costs of a whole declaration are weighed together")
        void tapAndReturnCostsAreWeighedTogether() {
            Permanent warrior = addCreatureReady(player1, new HollowWarrior());
            Permanent serpent = addCreatureReady(player1, new FloodtideSerpent());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new GloriousAnthem());

            assertThat(accepts(warrior, serpent)).isTrue();
            assertThat(accepts(warrior, serpent, bears)).isFalse();
        }

        @Test
        @CardUsed({FloodtideSerpent.class, GloriousAnthem.class})
        @DisplayName("A declaration whose return costs can't all be paid is rejected")
        void declarationThatCantPayItsReturnCostsIsRejected() {
            Permanent first = addCreatureReady(player1, new FloodtideSerpent());
            Permanent second = addCreatureReady(player1, new FloodtideSerpent());
            harness.addToBattlefield(player1, new GloriousAnthem());
            enterDeclareAttackers();

            assertThatThrownBy(() -> declare(List.of(index(first), index(second))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough permanents to return to hand (2 required)");
            harness.assertOnBattlefield(player1, "Glorious Anthem");
        }

        @Test
        @CardUsed({ExaltedDragon.class, FloodedWoodlands.class})
        @DisplayName("A creature's own sacrifice cost and another permanent's sacrifice cost share the same lands")
        void ownAndImposedSacrificeCostsArePooled() {
            Permanent dragon = addCreatureReady(player1, new ExaltedDragon());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new FloodedWoodlands());
            harness.addToBattlefield(player1, new Forest());

            assertThat(accepts(dragon)).isTrue();
            assertThat(accepts(bears)).isTrue();
            assertThat(accepts(dragon, bears)).isFalse();

            harness.addToBattlefield(player1, new Forest());

            assertThat(accepts(dragon, bears)).isTrue();
        }

        @Test
        @CardUsed({ExaltedDragon.class})
        @DisplayName("A declaration whose sacrifice costs can't all be paid is rejected")
        void declarationThatCantPayItsSacrificeCostsIsRejected() {
            Permanent first = addCreatureReady(player1, new ExaltedDragon());
            Permanent second = addCreatureReady(player1, new ExaltedDragon());
            harness.addToBattlefield(player1, new Forest());
            enterDeclareAttackers();

            assertThatThrownBy(() -> declare(List.of(index(first), index(second))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough permanents to sacrifice to attack (2 required)");
            harness.assertOnBattlefield(player1, "Forest");
        }
    }

    /** Puts a permanent with {@code limit} as its only ability onto player2's battlefield. */
    private void addLimit(com.github.laxika.magicalvibes.model.effect.CombatCreatureLimitEffect limit) {
        com.github.laxika.magicalvibes.model.Card card = new com.github.laxika.magicalvibes.model.Card();
        card.addStaticEffect(limit);
        gd.playerBattlefields.get(player2.getId()).add(new Permanent(card));
    }

    @Nested
    @DisplayName("Recording the declaration in the turn history")
    class TurnHistoryOfAttacks {

        @Test
        @CardUsed(JaceBeleren.class)
        @DisplayName("An attack on a planeswalker records it with its controller and is no attack on that player")
        void planeswalkerAttackRecordsTheAttackedPermanent() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
            enterDeclareAttackers();

            declare(List.of(index(bears)), Map.of(index(bears), planeswalker.getId()));

            AttackEvent declaration = AttackHistory.declarations(gd.turnHistory()).findFirst().orElseThrow();
            assertThat(declaration.attackedPermanents().get(planeswalker.getId()))
                    .isEqualTo(new AttackEvent.AttackedPermanent(player2.getId(), true, false));
            assertThat(AttackHistory.attacked(gd.turnHistory(), player1.getId())).isTrue();
            assertThat(CombatHistoryFixtures.playersAttackedBy(gd.turnHistory(), bears.getId())).isEmpty();
            assertThat(AttackHistory.playersWhoAttackedPlayerOrPlaneswalker(gd.turnHistory(), player2.getId()))
                    .containsExactly(player1.getId());
        }

        @Test
        @CardUsed(com.github.laxika.magicalvibes.cards.c.ChangelingOutcast.class)
        @DisplayName("A changeling is declared as every creature type (CR 702.73a)")
        void changelingIsDeclaredAsEveryCreatureType() {
            Permanent changeling = addCreatureReady(player1, new com.github.laxika.magicalvibes.cards.c.ChangelingOutcast());
            enterDeclareAttackers();

            declare(List.of(index(changeling)));

            assertThat(AttackHistory.countAttackersDeclaredBy(gd.turnHistory(), player1.getId(),
                    declared -> declared.getCard().getSubtypes().contains(CardSubtype.GOBLIN))).isEqualTo(1);
            assertThat(CombatHistoryFixtures.playersAttackedBy(gd.turnHistory(), changeling.getId()))
                    .containsExactly(player2.getId());
        }
    }
}
