package com.github.laxika.magicalvibes.service.battlefield;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LockTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CreatureControlServiceTest {

    @Test
    @DisplayName("Gaining control of a permanent restarts echo's \"since your last upkeep\" count (CR 702.30a)")
    void changingControlRestartsTheUpkeepCount() {
        Permanent creature = new Permanent(createCreatureCard("Echo creature"));
        gd.playerBattlefields.get(player1Id).add(creature);
        creature.markControllerUpkeepStarted();
        creature.markControllerUpkeepStarted();

        applySteal(player2Id, creature, Duration.PERMANENT, null);

        assertThat(creature.getControllerUpkeepsSinceControlled()).isZero();
    }

    @Mock private GameLogService gameLogService;
    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;

    @Mock private com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService
            triggeredAbilityStackService;
    @InjectMocks private CreatureControlService creatureControlService;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        org.springframework.test.util.ReflectionTestUtils.setField(creatureControlService, "durationClock",
                new DurationClock(predicateEvaluationService, gameQueryService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.turn.PhasingService.class)));
        org.mockito.Mockito.doAnswer(invocation -> {
            com.github.laxika.magicalvibes.testutil.TestStackDoor.enqueue(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(triggeredAbilityStackService).putDelayed(any(), any());

        lenient().when(gameQueryService.findPermanentById(eq(gd), any(UUID.class)))
                .thenAnswer(inv -> {
                    UUID id = inv.getArgument(1);
                    for (UUID pid : gd.orderedPlayerIds) {
                        for (Permanent p : gd.playerBattlefields.get(pid)) {
                            if (p.getId().equals(id)) return p;
                        }
                    }
                    return null;
                });
    }

    private DurationClock durationClock() {
        return (DurationClock) org.springframework.test.util.ReflectionTestUtils.getField(creatureControlService,
                "durationClock");
    }

    private Card createCreatureCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private Permanent addCreature(UUID playerId, String name) {
        Card card = createCreatureCard(name);
        Permanent permanent = new Permanent(card);
        permanent.setSummoningSick(false);
        gd.playerBattlefields.get(playerId).add(permanent);
        return permanent;
    }

    private void applySteal(UUID newControllerId, Permanent target, Duration duration,
                            UUID sourcePermanentId) {
        Duration controlDuration = Duration.UNTIL_END_OF_TURN.equals(duration) ? Duration.UNTIL_END_OF_TURN
                : Duration.WHILE_SOURCE_ON_BATTLEFIELD.equals(duration) ? Duration.WHILE_SOURCE_ON_BATTLEFIELD
                : Duration.WHILE_SOURCE_TAPPED.equals(duration) ? Duration.WHILE_SOURCE_TAPPED
                : Duration.PERMANENT;
        creatureControlService.applyControlEffect(gd, newControllerId, target,
                new GainControlOfTargetEffect(controlDuration), duration, sourcePermanentId, "Test Source");
    }

    @Nested
    @DisplayName("applyControlEffect")
    class ApplyControlEffect {

        @Test
        @DisplayName("Moves creature to the new controller's battlefield")
        void movesCreatureBetweenBattlefields() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");

            applySteal(player2Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(gd.playerBattlefields.get(player1Id))
                    .noneMatch(p -> p.getId().equals(bear.getId()));
            assertThat(gd.playerBattlefields.get(player2Id))
                    .anyMatch(p -> p.getId().equals(bear.getId()));
        }

        @Test
        @DisplayName("Ends source-controlled exile play permissions on control change")
        void endsSourceControlledExilePlayPermissionsOnControlChange() {
            Permanent source = addCreature(player1Id, "Source");
            UUID exiledCardId = UUID.randomUUID();
            gd.grantExilePlayPermission(exiledCardId, new ExilePlayPermissionEffect(player1Id), source.getId(),
                    player1Id, Duration.WHILE_SOURCE_CONTROLLED);

            applySteal(player2Id, source, Duration.PERMANENT, null);

            assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(exiledCardId);
        }

        @Test
        @DisplayName("Removes a controlled creature from combat")
        void removesCreatureFromCombat() {
            Permanent attacker = addCreature(player1Id, "Attacker");
            attacker.setAttacking(true);
            Permanent blocker = addCreature(player2Id, "Blocker");
            blocker.setBlocking(true);
            blocker.addBlockingTargetId(attacker.getId());

            applySteal(player1Id, blocker, Duration.PERMANENT, null);

            assertThat(blocker.isBlocking()).isFalse();
            assertThat(blocker.getBlockingTargetIds()).isEmpty();
            assertThat(attacker.isBlockedWithoutBlockers()).isTrue();
        }

        @Test
        @DisplayName("Sets creature as summoning sick after stealing (CR 302.6)")
        void setsSummoningSick() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            assertThat(bear.isSummoningSick()).isFalse();

            applySteal(player2Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(bear.isSummoningSick()).isTrue();
        }

        @Test
        @DisplayName("Moving between battlefields keeps the CR 613.7 timestamp")
        void keepsTimestampOnControlChange() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            long stamp = bear.getTimestamp();

            applySteal(player2Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(bear.getTimestamp()).isEqualTo(stamp);
        }

        @Test
        @DisplayName("Records original owner in stolenCreatures map")
        void recordsOriginalOwner() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");

            applySteal(player2Id, bear, Duration.PERMANENT, null);

            assertThat(gd.stolenCreatures).containsEntry(bear.getId(), player1Id);
        }

        @Test
        @DisplayName("Stealing an already-stolen creature keeps the original owner record")
        void doesNotOverwriteOriginalOwnerOnSecondSteal() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");

            applySteal(player2Id, bear, Duration.PERMANENT, null);
            applySteal(player2Id, bear, Duration.PERMANENT, null);

            assertThat(gd.stolenCreatures).containsEntry(bear.getId(), player1Id);
        }

        @Test
        @DisplayName("Effect on a creature the player already controls causes no move and no log")
        void doesNothingWhenAlreadyControlled() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");

            applySteal(player1Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(gd.playerBattlefields.get(player1Id))
                    .anyMatch(p -> p.getId().equals(bear.getId()));
            assertThat(bear.isSummoningSick()).isFalse();
            assertThat(gd.stolenCreatures).isEmpty();
            verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
        }

        @Test
        @DisplayName("Logs the control change to the game log")
        void logsControlChange() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");

            applySteal(player2Id, bear, Duration.UNTIL_END_OF_TURN, null);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Player2 gains control of Grizzly Bears.")));
        }

        @Test
        @DisplayName("The newest control effect wins over an earlier one (CR 613.7)")
        void latestEffectWins() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");

            applySteal(player1Id, bear, Duration.PERMANENT, null);
            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);

            applySteal(player2Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
        }
    }

    @Nested
    @DisplayName("exchangeControl")
    class ExchangeControl {

        @Test
        @DisplayName("Ascend counts each player's permanents only after both have moved")
        void ascendIsCheckedAfterBothMoved() {
            var ascend = org.mockito.Mockito.mock(
                    com.github.laxika.magicalvibes.service.effect.normalfx.AscendEffectHandler.class);
            org.springframework.test.util.ReflectionTestUtils.setField(creatureControlService, "ascendEffectHandler",
                    ascend);
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            Permanent giant = addCreature(player2Id, "Hill Giant");
            List<Integer> counts = new ArrayList<>();
            org.mockito.Mockito.doAnswer(invocation -> {
                counts.add(gd.playerBattlefields.get(invocation.<UUID>getArgument(1)).size());
                return null;
            }).when(ascend).checkPermanentAscend(eq(gd), any(UUID.class));

            creatureControlService.exchangeControl(gd, bear, player2Id, giant, player1Id,
                    new GainControlOfTargetEffect(Duration.PERMANENT), Duration.PERMANENT, "Switcheroo");

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(giant);
            assertThat(gd.playerBattlefields.get(player2Id)).containsExactly(bear);
            assertThat(counts).containsExactly(1, 1);
        }
    }

    @Nested
    @DisplayName("applyControlEffects")
    class ApplyControlEffects {

        @Test
        @DisplayName("Moves every given permanent to the new controller and returns them")
        void movesEveryPermanent() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            Permanent giant = addCreature(player1Id, "Hill Giant");
            GainControlOfTargetEffect effect = new GainControlOfTargetEffect(Duration.UNTIL_END_OF_TURN);

            List<Permanent> applied = creatureControlService.applyControlEffects(gd, player2Id, List.of(bear, giant),
                    effect, Duration.UNTIL_END_OF_TURN, null, "Insurrection");

            assertThat(applied).containsExactly(bear, giant);
            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear, giant);
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bear, giant);
        }

        @Test
        @DisplayName("Skips a permanent that can't be controlled by other players")
        void skipsUncontrollablePermanent() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            Permanent beast = addCreature(player1Id, "Guardian Beast");
            when(gameQueryService.cantBeControlledByOtherPlayers(gd, beast)).thenReturn(true);
            GainControlOfTargetEffect effect = new GainControlOfTargetEffect(Duration.PERMANENT);

            List<Permanent> applied = creatureControlService.applyControlEffects(gd, player2Id, List.of(bear, beast),
                    effect, Duration.PERMANENT, null, "Insurrection");

            assertThat(applied).containsExactly(bear);
            assertThat(gd.playerBattlefields.get(player1Id)).contains(beast);
        }

        @Test
        @DisplayName("Keys a source-scoped control effect to its source")
        void keysSourceScopedEffect() {
            Permanent source = addCreature(player2Id, "The Wretched");
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            GainControlOfTargetEffect effect = new GainControlOfTargetEffect(Duration.WHILE_SOURCE_ON_BATTLEFIELD);

            creatureControlService.applyControlEffects(gd, player2Id, List.of(bear), effect,
                    Duration.WHILE_SOURCE_ON_BATTLEFIELD, source.getId(), "The Wretched");

            assertThat(gd.newestControlEffectFor(bear.getId()).sourcePermanentId()).isEqualTo(source.getId());
        }

        @Test
        @DisplayName("Gives each permanent to its own new controller in one change")
        void givesEachPermanentToItsOwnController() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            Permanent giant = addCreature(player2Id, "Hill Giant");
            GainControlOfTargetEffect effect = new GainControlOfTargetEffect(Duration.PERMANENT);

            List<Permanent> applied = creatureControlService.applyControlEffects(gd, List.of(
                            new CreatureControlService.ControlGrant(bear, player2Id),
                            new CreatureControlService.ControlGrant(giant, player1Id)),
                    effect, Duration.PERMANENT, null, "Order of Succession");

            assertThat(applied).containsExactly(bear, giant);
            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear).doesNotContain(giant);
            assertThat(gd.playerBattlefields.get(player1Id)).contains(giant).doesNotContain(bear);
        }

        @Test
        @DisplayName("Skips only the grant of a permanent that can't be controlled by other players")
        void skipsOnlyTheUncontrollableGrant() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            Permanent beast = addCreature(player2Id, "Guardian Beast");
            when(gameQueryService.cantBeControlledByOtherPlayers(gd, beast)).thenReturn(true);
            GainControlOfTargetEffect effect = new GainControlOfTargetEffect(Duration.PERMANENT);

            List<Permanent> applied = creatureControlService.applyControlEffects(gd, List.of(
                            new CreatureControlService.ControlGrant(bear, player2Id),
                            new CreatureControlService.ControlGrant(beast, player1Id)),
                    effect, Duration.PERMANENT, null, "Order of Succession");

            assertThat(applied).containsExactly(bear);
            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear, beast);
        }
    }

    @Nested
    @DisplayName("reconcileControl")
    class ReconcileControl {

        @Test
        @DisplayName("Expired until-end-of-turn effect reverts the creature to its owner")
        void expiredStealRevertsToOwner() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            applySteal(player1Id, bear, Duration.UNTIL_END_OF_TURN, null);

            gd.expireFloatingEffects(fe -> Duration.UNTIL_END_OF_TURN.equals(fe.duration()));
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
            assertThat(gd.stolenCreatures).doesNotContainKey(bear.getId());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Grizzly Bears returns to Player2's control.")));
        }

        @Test
        @DisplayName("Counter-conditioned control ends when the counter is removed")
        void counterConditionedStealEndsWhenCounterIsRemoved() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            bear.setCounterCount(CounterType.SHIELD, 1);
            PermanentHasCountersPredicate hasShield = new PermanentHasCountersPredicate(CounterType.SHIELD);
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(eq(bear), eq(hasShield), any()))
                    .thenAnswer(invocation -> bear.getCounterCount(CounterType.SHIELD) > 0);

            creatureControlService.applyControlEffect(gd, player1Id, bear,
                    GainControlOfTargetEffect.whileMatches(Subjects.targetDeclaredElsewhere(), hasShield),
                    Duration.PERMANENT, null, "Shield Broker");
            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);

            bear.setCounterCount(CounterType.SHIELD, 0);
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
            assertThat(gd.stolenCreatures).doesNotContainKey(bear.getId());
        }

        @Test
        @DisplayName("Expired temporary steal falls back to a still-active earlier control effect, not the owner")
        void expiredStealFallsBackToEarlierEffect() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent sower = addCreature(player1Id, "Sower of Temptation");
            applySteal(player1Id, bear, Duration.WHILE_SOURCE_ON_BATTLEFIELD, sower.getId());
            applySteal(player2Id, bear, Duration.UNTIL_END_OF_TURN, null);
            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);

            gd.expireFloatingEffects(fe -> Duration.UNTIL_END_OF_TURN.equals(fe.duration()));
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);
            assertThat(gd.stolenCreatures).containsEntry(bear.getId(), player2Id);
        }

        @Test
        @DisplayName("Source leaving the battlefield ends its effect; a later effect keeps control")
        void sourceDeathLeavesLaterEffectActive() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent sower = addCreature(player1Id, "Sower of Temptation");
            applySteal(player1Id, bear, Duration.WHILE_SOURCE_ON_BATTLEFIELD, sower.getId());
            applySteal(player1Id, bear, Duration.UNTIL_END_OF_TURN, null);

            gd.playerBattlefields.get(player1Id).remove(sower);
            durationClock().sourceLeft(gd, sower.getId());
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);
        }

        @Test
        @DisplayName("Expires a while-source effect when its creator no longer controls the source")
        void expiresEffectWhenSourceChangesController() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent olivia = addCreature(player1Id, "Olivia Voldaren");
            applySteal(player1Id, bear, Duration.WHILE_SOURCE_ON_BATTLEFIELD, olivia.getId());
            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);

            gd.playerBattlefields.get(player1Id).remove(olivia);
            gd.playerBattlefields.get(player2Id).add(olivia);
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
            assertThat(gd.floatingEffects).noneMatch(fe -> fe.isControlEffect());
        }

        @Test
        @DisplayName("Expires a while-source lock when its creator no longer controls the source")
        void expiresLockWhenSourceChangesController() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent source = addCreature(player1Id, "Possession Engine");
            gd.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), source.getCard().getName(), source.getId(), player1Id,
                    new LockTargetPermanentEffect(true, true, false,
                            Duration.WHILE_SOURCE_ON_BATTLEFIELD),
                    bear.getId(), null, null, Duration.WHILE_SOURCE_ON_BATTLEFIELD, 0));

            gd.playerBattlefields.get(player1Id).remove(source);
            gd.playerBattlefields.get(player2Id).add(source);
            creatureControlService.reconcileControl(gd);

            assertThat(gd.floatingEffects)
                    .noneMatch(fe -> source.getId().equals(fe.sourcePermanentId()));
        }

        @Test
        @DisplayName("Creates the WHILE_ATTACHED effect for an attached control Aura and steals the creature")
        void createsMissingControlAuraEffect() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Card auraCard = createCreatureCard("In Bolas's Clutches");
            auraCard.addStaticEffect(new ControlEnchantedCreatureEffect());
            Permanent aura = new Permanent(auraCard);
            aura.setAttachedTo(bear.getId());
            gd.playerBattlefields.get(player1Id).add(aura);

            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);
            assertThat(gd.floatingEffects).anyMatch(fe -> fe.isControlEffect()
                    && Duration.WHILE_ATTACHED.equals(fe.duration())
                    && aura.getId().equals(fe.sourcePermanentId()));
        }

        @Test
        @DisplayName("Cleans up records for permanents that left the battlefield")
        void cleansUpDepartedPermanents() {
            UUID goneId = UUID.randomUUID();
            gd.stolenCreatures.put(goneId, player2Id);
            gd.addFloatingEffect(new com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect(
                    UUID.randomUUID(), "Test", null, player1Id,
                    new GainControlOfTargetEffect(Duration.PERMANENT),
                    goneId, null, null, Duration.PERMANENT, 0));

            creatureControlService.reconcileControl(gd);

            assertThat(gd.stolenCreatures).doesNotContainKey(goneId);
            assertThat(gd.floatingEffects).noneMatch(fe -> fe.isControlEffect());
        }

        @Test
        @DisplayName("Aura control follows the Aura's current controller")
        void auraControlFollowsAuraController() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Card auraCard = createCreatureCard("In Bolas's Clutches");
            auraCard.addStaticEffect(new ControlEnchantedCreatureEffect());
            Permanent aura = new Permanent(auraCard);
            aura.setAttachedTo(bear.getId());
            gd.playerBattlefields.get(player1Id).add(aura);
            creatureControlService.applyControlEffect(gd, player1Id, bear,
                    new ControlEnchantedCreatureEffect(), Duration.WHILE_ATTACHED,
                    aura.getId(), auraCard.getName());
            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);

            // Someone steals the Aura itself: the enchanted creature follows.
            gd.playerBattlefields.get(player1Id).remove(aura);
            gd.playerBattlefields.get(player2Id).add(aura);
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
        }

        @Test
        @DisplayName("Gaining control of a control Aura moves the enchanted creature with it at once")
        void gainingControlOfControlAuraMovesEnchantedCreature() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            Card auraCard = createCreatureCard("Persuasion");
            auraCard.addStaticEffect(new ControlEnchantedCreatureEffect());
            Permanent aura = new Permanent(auraCard);
            aura.setAttachedTo(bear.getId());
            gd.playerBattlefields.get(player2Id).add(aura);
            creatureControlService.applyControlEffect(gd, player2Id, bear,
                    new ControlEnchantedCreatureEffect(), Duration.WHILE_ATTACHED,
                    aura.getId(), auraCard.getName());
            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);

            applySteal(player1Id, aura, Duration.PERMANENT, null);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(aura, bear);
        }
    }

    @Nested
    @DisplayName("WHILE_SOURCE_TAPPED control (Seasinger)")
    class WhileSourceTapped {

        @Test
        @DisplayName("Expires control when a maintained target predicate stops matching")
        void expiresWhenMaintainedTargetPredicateFails() {
            Permanent target = addCreature(player2Id, "Grizzly Bears");
            Permanent source = addCreature(player1Id, "Old Man of the Sea");
            source.tap();
            PermanentPowerAtMostSourcePowerPredicate predicate =
                    new PermanentPowerAtMostSourcePowerPredicate();
            GainControlOfTargetEffect effect =
                    GainControlOfTargetEffect.whileSourceRemainsTappedAndTargetMatches(predicate);
            creatureControlService.applyControlEffect(gd, player1Id, target, effect,
                    Duration.WHILE_SOURCE_REMAINS_TAPPED, source.getId(), source.getCard().getName());
            org.mockito.Mockito.doReturn(false).when(predicateEvaluationService)
                    .matchesPermanentPredicate(eq(target), eq(predicate), any());

            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(target);
            assertThat(gd.controlEffectsFor(target.getId())).isEmpty();
        }

        @Test
        @DisplayName("Control is retained while the source stays tapped")
        void retainedWhileTapped() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent seasinger = addCreature(player1Id, "Seasinger");
            seasinger.tap();
            applySteal(player1Id, bear, Duration.WHILE_SOURCE_TAPPED, seasinger.getId());
            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);

            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);
        }

        @Test
        @DisplayName("onSourcesUntapped reverts the creature the moment the source untaps")
        void revertsWhenSourceUntaps() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent seasinger = addCreature(player1Id, "Seasinger");
            seasinger.tap();
            applySteal(player1Id, bear, Duration.WHILE_SOURCE_TAPPED, seasinger.getId());

            seasinger.untap();
            creatureControlService.onSourcesUntapped(gd, List.of(seasinger));

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
            assertThat(gd.floatingEffects).noneMatch(fe -> fe.isControlEffect());
        }

        @Test
        @DisplayName("reconcileControl expires the effect when the source is untapped")
        void reconcileExpiresWhenUntapped() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent seasinger = addCreature(player1Id, "Seasinger");
            seasinger.tap();
            applySteal(player1Id, bear, Duration.WHILE_SOURCE_TAPPED, seasinger.getId());

            seasinger.untap();
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
        }

        @Test
        @DisplayName("Source leaving the battlefield ends the steal")
        void revertsWhenSourceLeaves() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent seasinger = addCreature(player1Id, "Seasinger");
            seasinger.tap();
            applySteal(player1Id, bear, Duration.WHILE_SOURCE_TAPPED, seasinger.getId());

            gd.playerBattlefields.get(player1Id).remove(seasinger);
            durationClock().sourceLeft(gd, seasinger.getId());
            creatureControlService.reconcileControl(gd);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(bear);
        }

        @Test
        @DisplayName("onSourcesUntapped ignores permanents that hold no tapped-control effect")
        void ignoresUnrelatedUntap() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            Permanent other = addCreature(player1Id, "Air Elemental");
            applySteal(player1Id, bear, Duration.PERMANENT, null);
            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);

            creatureControlService.onSourcesUntapped(gd, List.of(other));

            assertThat(gd.playerBattlefields.get(player1Id)).contains(bear);
        }
    }

    @Nested
    @DisplayName("derived views")
    class DerivedViews {

        @Test
        @DisplayName("isStolenUntilEndOfTurn is true for a plain temporary steal")
        void stolenUntilEndOfTurn() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            applySteal(player1Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(gd.isStolenUntilEndOfTurn(bear.getId())).isTrue();
        }

        @Test
        @DisplayName("isStolenUntilEndOfTurn is false for a temporary effect on your own creature")
        void notStolenWhenOwnCreature() {
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            applySteal(player1Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(gd.isStolenUntilEndOfTurn(bear.getId())).isFalse();
        }

        @Test
        @DisplayName("isStolenUntilEndOfTurn is false when a permanent steal would survive cleanup")
        void notStolenWhenPermanentEffectHoldsIt() {
            Permanent bear = addCreature(player2Id, "Grizzly Bears");
            applySteal(player1Id, bear, Duration.PERMANENT, null);
            applySteal(player1Id, bear, Duration.UNTIL_END_OF_TURN, null);

            assertThat(gd.isStolenUntilEndOfTurn(bear.getId())).isFalse();
        }
    }

    @Nested
    @DisplayName("source control change")
    class SourceControlChange {

        @Test
        @DisplayName("A 'for as long as you control [source]' keyword grant ends when its creator loses the source")
        void keywordGrantEndsWhenCreatorLosesSource() {
            Permanent angel = addCreature(player1Id, "Aegis Angel");
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            addIndestructibleGrant(angel, bear);

            applySteal(player2Id, angel, Duration.PERMANENT, null);

            assertThat(gd.floatingEffects).noneMatch(fe -> fe.effect() instanceof GrantKeywordEffect);
        }

        @Test
        @DisplayName("The keyword grant survives while its creator keeps the source")
        void keywordGrantSurvivesWhenSourceStays() {
            Permanent angel = addCreature(player1Id, "Aegis Angel");
            Permanent bear = addCreature(player1Id, "Grizzly Bears");
            addIndestructibleGrant(angel, bear);

            applySteal(player2Id, bear, Duration.PERMANENT, null);

            assertThat(gd.floatingEffects).anyMatch(fe -> fe.effect() instanceof GrantKeywordEffect);
        }

        private void addIndestructibleGrant(Permanent source, Permanent affected) {
            gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Aegis Angel",
                    source.getId(), player1Id,
                    new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.target(),
                            Duration.WHILE_SOURCE_ON_BATTLEFIELD),
                    affected.getId(), null, null, Duration.WHILE_SOURCE_ON_BATTLEFIELD, 0));
        }
    }
}
