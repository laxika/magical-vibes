package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.model.effect.CantAttackThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ReturnEnchantedCreaturesYouControlToHandInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnattachTriggerSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.turn.PhasingService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import org.springframework.beans.factory.ObjectProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.github.laxika.magicalvibes.service.event.VisualCueService;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.github.laxika.magicalvibes.model.effect.ExileIfLeavesBattlefieldEffect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PermanentRemovalServiceTest {

    @Test
    @DisplayName("An Aura put into the graveyard for an illegal attachment keeps its host for leave triggers")
    void illegalAuraAttachmentRetainsItsHostForLeaveTriggers() {
        Permanent aura = new Permanent(createEnchantment("Leaving Aura"));
        UUID hostId = UUID.randomUUID();
        aura.setAttachedTo(hostId);
        when(auraAttachmentService.enforceAttachmentLegality(eq(gd), any())).thenReturn(
                new AuraAttachmentService.AttachmentSweepResult(List.of(
                        new AuraAttachmentService.OrphanedAuraRemoval(aura.getCard(), player1Id, aura)), false));

        assertThat(prs.enforceAttachmentLegality(gd)).isTrue();

        assertThat(aura.getAttachedTo()).isEqualTo(hostId);
    }

    @Test
    @DisplayName("Permanents of one batch are all snapshotted inside one leave batch while each leaves")
    void batchSnapshotsAllInsideOneLeaveBatch() {
        Permanent first = addPermanent(player1Id, createEnchantment("First"));
        Permanent second = addPermanent(player1Id, createEnchantment("Second"));
        List<Set<UUID>> snapshotted = new java.util.ArrayList<>();
        List<Integer> depths = new java.util.ArrayList<>();

        departureService.departNow(gd, DepartureBatch.moving(List.of(first, second), Destination.hand()),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    snapshotted.add(Set.copyOf(gd.leavingTogether.keySet()));
                    depths.add(gd.permanentLeaveNotificationDepth);
                }));

        Set<UUID> both = Set.of(first.getId(), second.getId());
        assertThat(snapshotted).containsExactly(both, both);
        assertThat(depths).containsExactly(1, 1);
        assertThat(gd.leavingTogether).isEmpty();
        assertThat(gd.permanentLeaveNotificationDepth).isZero();
    }

    @Test
    @DisplayName("A deferred mana-ability trigger remembers the controller of a permanent that leaves")
    void deferredManaTriggerRemembersControllerWhenPermanentLeaves() {
        Card card = new Card();
        card.setName("Leaving land");
        card.setType(CardType.LAND);
        Permanent land = addPermanent(player2Id, card);
        var entry = TestStackDoor.triggered(new Card(), player1Id, "Damage trigger", List.of());
        entry.setTriggeringPermanentId(land.getId());
        entry.setTriggeringPermanentControllerId(player1Id);
        gd.pendingManaAbilityTriggers.add(entry);

        prs.removePermanentToHand(gd, land);

        assertThat(entry.getRemovedPermanentControllers()).containsEntry(land.getId(), player2Id);
    }

    @Test
    @DisplayName("A pending ability records the last known controller of its departing source")
    void pendingAbilityRecordsTheLastControllerOfItsSource() {
        Card card = new Card();
        card.setName("Leaving creature");
        card.setType(CardType.CREATURE);
        Permanent creature = addPermanent(player2Id, card);
        var entry = TestStackDoor.triggered(card, player1Id, "Its trigger", List.of(), 0, creature.getId());
        gd.stack.add(entry);

        prs.removePermanentToHand(gd, creature);

        assertThat(entry.getSourcePermanentControllerId()).isEqualTo(player2Id);
        assertThat(entry.getControllerId()).isEqualTo(player1Id);
    }

    @Test
    @DisplayName("Phases in permanents a source held phased out when that source leaves")
    void releasesPhasedOutPermanentsWhenSourceLeavesWithoutExiledCards() {
        Permanent source = addPermanent(player1Id, createEnchantment("Phasing source"));

        prs.removePermanentToHand(gd, source);

        verify(phasingService).phaseInWhenSourceLeaves(gd, source.getId());
        assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(source);
    }

    @Test
    @DisplayName("A pending trigger records the last known controller of its departing triggering permanent")
    void preservesLastControllerForPendingOptionalCreatureTrigger() {
        Card card = new Card();
        card.setName("Leaving creature");
        card.setType(CardType.CREATURE);
        Permanent creature = addPermanent(player2Id, card);
        var effect = new com.github.laxika.magicalvibes.model.effect.MayEffect(
                new com.github.laxika.magicalvibes.model.effect.DrawCardEffect(1), "Draw?", null,
                com.github.laxika.magicalvibes.model.MayChoicePlayer.TRIGGERING_PERMANENT_CONTROLLER);
        var entry = TestStackDoor.triggered(new Card(), player1Id, "Optional trigger", List.of(effect));
        entry.setTriggeringPermanentId(creature.getId());
        entry.setTriggeringPermanentControllerId(player1Id);
        gd.stack.add(entry);

        prs.removePermanentToHand(gd, creature);

        assertThat(entry.getRemovedPermanentControllers()).containsEntry(creature.getId(), player2Id);
        assertThat(entry.getControllerId()).isEqualTo(player1Id);
    }

    /** A sweep that found nothing to clean up. */
    private static final AuraAttachmentService.AttachmentSweepResult NO_ATTACHMENT_CHANGE =
            new AuraAttachmentService.AttachmentSweepResult(List.of(), false);

    @Mock
    private GraveyardService graveyardService;

    @Mock
    private BattlefieldEntryService battlefieldEntryService;

    @Mock
    private com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport;

    @Mock
    private DamagePreventionService damagePreventionService;

    @Mock
    private AuraAttachmentService auraAttachmentService;

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private GameLogService gameLogService;

    @Mock
    private ExileService exileService;

    @Mock
    private CreatureControlService creatureControlService;

    @Mock
    private UnattachTriggerSupport unattachTriggerSupport;

    @Mock
    private PhasingService phasingService;

    @Mock
    private VisualCueService visualCueService;

    @Mock
    private com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService triggeredAbilityStackService;

    @Mock
    private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    @Mock
    private ObjectProvider<LayerSystemService> layerSystemServiceProvider;

    @Mock
    private LayerSystemService layerSystemService;

    @InjectMocks
    private PermanentRemovalService prs;
    private DepartureService departureService;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.triggeredAbilityCanMoveCreatureToken(any(), any())).thenReturn(true);
        lenient().when(gameQueryService.delayedTriggeredAbilityCanMoveCreatureToken(any(), any())).thenReturn(true);
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(auraAttachmentService.removeOrphanedAuras(any(), any())).thenReturn(NO_ATTACHMENT_CHANGE);
        lenient().when(layerSystemServiceProvider.getObject()).thenReturn(layerSystemService);
        lenient().when(gameQueryService.findPermanentById(any(), any())).thenAnswer(invocation -> {
            UUID permanentId = invocation.getArgument(1);
            return gd.playerBattlefields.values().stream().flatMap(List::stream)
                    .filter(permanent -> permanent.getId().equals(permanentId)).findFirst().orElse(null);
        });
        org.springframework.test.util.ReflectionTestUtils.setField(prs, "battlefieldEntryBatchSupport",
                battlefieldEntryBatchSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(prs, "durationClock",
                new DurationClock(null, gameQueryService, phasingService));
        departureService = new DepartureService(gameQueryService, prs, graveyardService,
                grantedTriggeredAbilitySupport, gameLogService);
        org.springframework.test.util.ReflectionTestUtils.setField(prs, "departureService", departureService);
        // The stack door puts a delayed ability on the stack (its own routes are TriggeredAbilityStackServiceTest's).
        org.springframework.test.util.ReflectionTestUtils.setField(prs, "triggeredAbilityStackService",
                triggeredAbilityStackService);
        org.mockito.Mockito.lenient().doAnswer(invocation -> {
            com.github.laxika.magicalvibes.testutil.TestStackDoor.enqueue(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(triggeredAbilityStackService).putDelayed(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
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
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
    }

    private static Card createCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{2}");
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private static Card createArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        return card;
    }

    private static Card createEnchantment(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost("{1}{W}");
        return card;
    }

    private static Card createEquipmentWithSacrificeOnUnattach(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{2}");
        card.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        card.addTrigger(Triggers.becomesUnattachedFromPermanent(), SacrificeSelfEffect.ofTriggeringPermanent());
        return card;
    }

    private static Card createIndestructibleCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{2}");
        card.setPower(2);
        card.setToughness(2);
        card.setKeywords(Set.of(Keyword.INDESTRUCTIBLE));
        return card;
    }

    private Permanent addPermanent(UUID playerId, Card card) {
        Permanent permanent = new Permanent(card);
        permanent.setSummoningSick(false);
        gd.playerBattlefields.get(playerId).add(permanent);
        return permanent;
    }

    /**
     * Matches {@code permanent} or the last-known copy of it that the departure hands on to the graveyard
     * (CR 608.2h).
     */
    private static Permanent samePermanent(Permanent permanent) {
        return argThat(candidate -> candidate != null && candidate.getId().equals(permanent.getId()));
    }

    private void verifyReturnedTogether(Card... cards) {
        verify(battlefieldEntryBatchSupport).begin(eq(gd), argThat(entering -> entering.stream()
                .map(com.github.laxika.magicalvibes.model.BattlefieldEntryCard::card).toList().equals(List.of(cards))));
    }

    private void stubGraveyardForCreature(Permanent target, UUID ownerId) {
        when(gameQueryService.isCreature(gd, target)).thenReturn(true);
        lenient().when(gameQueryService.isArtifact(gd, target)).thenReturn(false);
        lenient().when(gameQueryService.isArtifact(target)).thenReturn(false);
        when(graveyardService.addCardToGraveyard(eq(gd), eq(ownerId), any(Card.class), eq(Zone.BATTLEFIELD),
                any(UUID.class), any(Permanent.class), eq(false))).thenReturn(true);
    }

    @Nested
    @DisplayName("removePermanentToGraveyard")
    class RemovePermanentToGraveyard {

        @Test
        @DisplayName("A permanent put into another player's graveyard keeps its battlefield controller for death processing")
        void explicitDestinationKeepsTheBattlefieldControllerForDeathProcessing() {
            Permanent creature = addPermanent(player1Id, createCreature("Exchanged creature"));
            stubGraveyardForCreature(creature, player2Id);

            boolean result = prs.removePermanentTo(gd, creature, new Destination.Graveyard(player2Id));

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(creature);
            verify(graveyardService).addCardToGraveyard(eq(gd), eq(player2Id), eq(creature.getOriginalCard()),
                    eq(Zone.BATTLEFIELD), eq(player1Id), samePermanent(creature), eq(false));
        }

        @Test
        @DisplayName("A triggering permanent leaving while its ability resolves updates that ability's last-known power")
        void triggeringPermanentLeavingDuringItsOwnResolutionUpdatesTheResolvingEntry() {
            Permanent creature = addPermanent(player1Id, createCreature("Pumped creature"));
            stubGraveyardForCreature(creature, player1Id);
            when(gameQueryService.getEffectivePower(gd, creature)).thenReturn(5);
            StackEntry resolving = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCreature("Watcher"),
                    player1Id, "Watcher's ability", List.of());
            resolving.setTriggeringPermanentId(creature.getId());
            resolving.setTriggeringPermanentPowerAtTrigger(2);
            gd.resolvingEntry = resolving;

            prs.removePermanentToGraveyard(gd, creature);

            assertThat(resolving.getTriggeringPermanentPowerAtTrigger()).isEqualTo(5);
        }

        @Test
        @DisplayName("Sacrificing a permanent records that its controller sacrificed a permanent")
        void sacrificeRecordsThatItsControllerSacrificed() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            stubGraveyardForCreature(bears, player1Id);
            when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player1Id);

            boolean result = prs.sacrificePermanentToGraveyard(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.turnHistory().events(ActionEvent.Sacrificed.class))
                    .containsExactly(new ActionEvent.Sacrificed(player1Id));
        }

        @Test
        @DisplayName("Removes permanent from battlefield and puts card in graveyard")
        void removesFromBattlefieldAndAddsToGraveyard() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            stubGraveyardForCreature(bears, player1Id);

            boolean result = prs.removePermanentToGraveyard(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            verify(graveyardService).addCardToGraveyard(eq(gd), eq(player1Id), eq(bears.getOriginalCard()),
                    eq(Zone.BATTLEFIELD), eq(player1Id), samePermanent(bears), eq(false));
        }

        @Test
        @DisplayName("Returns an enchanted creature to hand through a static replacement")
        void returnsEnchantedCreatureToHandInsteadOfGraveyard() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            Card magemark = createEnchantment("Necromancer's Magemark");
            magemark.addStaticEffect(new ReturnEnchantedCreaturesYouControlToHandInsteadOfDyingEffect());
            addPermanent(player1Id, magemark);
            when(gameQueryService.isCreature(gd, bears)).thenReturn(true);
            when(gameQueryService.isEnchanted(gd, bears)).thenReturn(true);
            when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player1Id);

            boolean result = prs.removePermanentToGraveyard(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            assertThat(gd.playerHands.get(player1Id)).contains(bears.getOriginalCard());
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any(Card.class), any(), any(), any(Permanent.class), anyBoolean());
        }

        @Test
        @DisplayName("Preserves a blocked attacker's status when its blocker leaves")
        void preservesBlockedStatusWhenBlockerLeaves() {
            Permanent attacker = addPermanent(player1Id, createCreature("Attacker"));
            attacker.setAttacking(true);
            Permanent blocker = addPermanent(player2Id, createCreature("Blocker"));
            blocker.setBlocking(true);
            blocker.addBlockingTargetId(attacker.getId());
            stubGraveyardForCreature(blocker, player2Id);

            prs.removePermanentToGraveyard(gd, blocker);

            assertThat(attacker.isBlockedWithoutBlockers()).isTrue();
        }

        @Test
        @DisplayName("Returns false when permanent is not on any battlefield")
        void returnsFalseWhenNotOnBattlefield() {
            Permanent bears = new Permanent(createCreature("Grizzly Bears"));

            boolean result = prs.removePermanentToGraveyard(gd, bears);

            assertThat(result).isFalse();
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any(Card.class), any(), any(), any(Permanent.class), anyBoolean());
        }

        @Test
        @DisplayName("Permanent with exileIfLeavesBattlefield is exiled instead of going to graveyard")
        void exileReplacementExileIfLeaves() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            bears.setExileIfLeavesBattlefield(true);

            boolean result = prs.removePermanentToGraveyard(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            verify(exileService).exileCard(gd, player1Id, bears.getOriginalCard());
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any(Card.class), any(), any(), any(Permanent.class), anyBoolean());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("exiled instead of going to the graveyard")));
        }

        @Test
        @DisplayName("Permanent with exileIfDying is exiled instead of going to graveyard")
        void exileReplacementExileIfDying() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            bears.setExileIfDying(true);
            when(gameQueryService.grantedAbilitySurvivesRemoval(eq(gd), samePermanent(bears),
                    eq(bears.getExileIfDyingTimestamp()))).thenReturn(true);

            boolean result = prs.removePermanentToGraveyard(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            verify(exileService).exileCard(gd, player1Id, bears.getOriginalCard());
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any(Card.class), any(), any(), any(Permanent.class), anyBoolean());
        }

        @Test
        @DisplayName("A permanent under an exile-instead-of-dying effect is exiled instead of going to graveyard")
        void exileReplacementExileInsteadOfDie() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPermanent("Test",
                    null, player1Id, new com.github.laxika.magicalvibes.model.effect.MarkTargetCreatureExileInsteadOfDieThisTurnEffect(),
                    bears.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

            boolean result = prs.removePermanentToGraveyard(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            verify(exileService).exileCard(gd, player1Id, bears.getOriginalCard());
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any(Card.class), any(), any(), any(Permanent.class), anyBoolean());
        }

        @Test
        @DisplayName("Stolen creature goes to original owner's graveyard")
        void stolenCreatureGoesToOriginalOwnersGraveyard() {
            Permanent stolen = addPermanent(player1Id, createCreature("Grizzly Bears"));
            gd.stolenCreatures.put(stolen.getId(), player2Id);
            stubGraveyardForCreature(stolen, player2Id);

            prs.removePermanentToGraveyard(gd, stolen);

            verify(graveyardService).addCardToGraveyard(eq(gd), eq(player2Id), eq(stolen.getOriginalCard()),
                    eq(Zone.BATTLEFIELD), eq(player1Id), samePermanent(stolen), eq(false));
            verify(graveyardService, never()).addCardToGraveyard(eq(gd), eq(player1Id), any(Card.class),
                    any(), any(), any(Permanent.class), anyBoolean());
        }

        @Test
        @DisplayName("Cleans up stolenCreatures entry after removal")
        void cleansUpStolenCreaturesEntry() {
            Permanent stolen = addPermanent(player1Id, createCreature("Grizzly Bears"));
            gd.stolenCreatures.put(stolen.getId(), player2Id);
            stubGraveyardForCreature(stolen, player2Id);

            prs.removePermanentToGraveyard(gd, stolen);

            assertThat(gd.stolenCreatures).doesNotContainKey(stolen.getId());
        }

        @Test
        @DisplayName("Creature death increments death count this turn")
        void creatureDeathIncreasesDeathCount() {
            gd.activePlayerId = player1Id;
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            stubGraveyardForCreature(bears, player1Id);
            int deathsBefore = DepartureHistory.countCreatureDeathsUnder(gd.turnHistory(), player1Id, card -> true);

            prs.removePermanentToGraveyard(gd, bears);

            int deathsAfter = DepartureHistory.countCreatureDeathsUnder(gd.turnHistory(), player1Id, card -> true);
            assertThat(deathsAfter).isEqualTo(deathsBefore + 1);
        }

        @Test
        @DisplayName("Non-creature permanent death does not increment creature death count")
        void nonCreatureDoesNotIncrementDeathCount() {
            gd.activePlayerId = player1Id;
            Permanent artifact = addPermanent(player1Id, createArtifact("Spellbook"));
            when(gameQueryService.isCreature(gd, artifact)).thenReturn(false);
            lenient().when(gameQueryService.isArtifact(gd, artifact)).thenReturn(true);
            lenient().when(gameQueryService.isArtifact(artifact)).thenReturn(true);
            when(graveyardService.addCardToGraveyard(eq(gd), eq(player1Id), any(Card.class),
                    eq(Zone.BATTLEFIELD), any(UUID.class), any(Permanent.class), eq(false))).thenReturn(true);
            int deathsBefore = DepartureHistory.countCreatureDeathsUnder(gd.turnHistory(), player1Id, card -> true);

            prs.removePermanentToGraveyard(gd, artifact);

            int deathsAfter = DepartureHistory.countCreatureDeathsUnder(gd.turnHistory(), player1Id, card -> true);
            assertThat(deathsAfter).isEqualTo(deathsBefore);
        }


        @Test
        @DisplayName("Records an enchantment put into a graveyard from the battlefield")
        void firesEnchantmentGraveyardTrigger() {
            gd.activePlayerId = player1Id;
            Permanent enchantment = addPermanent(player1Id, createEnchantment("Pacifism"));
            when(gameQueryService.isCreature(gd, enchantment)).thenReturn(false);
            lenient().when(gameQueryService.isArtifact(gd, enchantment)).thenReturn(false);
            lenient().when(gameQueryService.isArtifact(enchantment)).thenReturn(false);
            when(gameQueryService.isEnchantment(gd, enchantment)).thenReturn(true);
            when(graveyardService.addCardToGraveyard(eq(gd), eq(player1Id), any(Card.class),
                    eq(Zone.BATTLEFIELD), any(UUID.class), any(Permanent.class), eq(false))).thenReturn(true);

            prs.removePermanentToGraveyard(gd, enchantment);

            assertThat(DepartureHistory.deaths(gd.turnHistory())
                    .filter(death -> DepartureHistory.lastKnownCard(death).hasType(CardType.ENCHANTMENT))
                    .map(ZoneChangeEvent::ownerId)).containsExactly(player1Id);
        }

        @Test
        @DisplayName("Exiled card returns to battlefield when source permanent leaves")
        void exileReturnOnLeave() {
            Permanent source = addPermanent(player1Id, createCreature("Serra Angel"));
            stubGraveyardForCreature(source, player1Id);

            Card exiledCard = createCreature("Grizzly Bears");
            gd.addToExile(player2Id, exiledCard);
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(exiledCard, player2Id));

            prs.removePermanentToGraveyard(gd, source);

            assertThat(gd.exileReturnOnPermanentLeave).doesNotContainKey(source.getId());
            verify(phasingService).phaseInWhenSourceLeaves(gd, source.getId());
            verifyReturnedTogether(exiledCard);
        }

        @Test
        @DisplayName("Exiled card returns to hand when source leaves and returnToHand is true")
        void exileReturnToHandOnLeave() {
            Permanent source = addPermanent(player1Id, createCreature("Kitesail Freebooter"));
            stubGraveyardForCreature(source, player1Id);

            Card exiledCard = new Card();
            exiledCard.setName("Cancel");
            exiledCard.setType(CardType.INSTANT);
            gd.addToExile(player2Id, exiledCard);
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(exiledCard, player2Id, false, true));

            prs.removePermanentToGraveyard(gd, source);

            assertThat(gd.getPlayerExiledCards(player2Id))
                    .noneMatch(c -> c.getName().equals("Cancel"));
            assertThat(gd.exileReturnOnPermanentLeave).doesNotContainKey(source.getId());
            assertThat(gd.playerHands.get(player2Id))
                    .anyMatch(c -> c.getName().equals("Cancel"));
            verifyNoInteractions(battlefieldEntryBatchSupport);
        }

        @Test
        @DisplayName("Cards exiled by two sources removed together return in one entry batch once both have left")
        void sourcesLeavingTogetherReturnTheirCardsTogether() {
            Permanent first = addPermanent(player1Id, createEnchantment("First"));
            Permanent second = addPermanent(player1Id, createEnchantment("Second"));
            Card firstExiled = createCreature("Grizzly Bears");
            Card secondExiled = createCreature("Hill Giant");
            gd.addToExile(player2Id, firstExiled);
            gd.addToExile(player2Id, secondExiled);
            gd.addExileReturnOnPermanentLeave(first.getId(), new PendingExileReturn(firstExiled, player2Id));
            gd.addExileReturnOnPermanentLeave(second.getId(), new PendingExileReturn(secondExiled, player2Id));

            departureService.departNow(gd, DepartureBatch.moving(List.of(first, second), Destination.hand()),
                    DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) ->
                            verifyNoInteractions(battlefieldEntryBatchSupport)));

            verifyReturnedTogether(firstExiled, secondExiled);
            assertThat(gd.exileReturnHoldDepth).isZero();
            assertThat(gd.departedExileReturnSourceIds).isEmpty();
        }

        @Test
        @DisplayName("A card registered for return after its source left in the same departure still returns")
        void cardRegisteredAfterItsSourceLeftReturns() {
            Permanent source = addPermanent(player1Id, createEnchantment("Source"));
            Card exiledCard = createCreature("Grizzly Bears");

            departureService.departNow(gd, DepartureBatch.moving(List.of(source), Destination.hand()),
                    DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                        gd.addToExile(player2Id, exiledCard);
                        gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(exiledCard, player2Id));
                    }));

            verifyReturnedTogether(exiledCard);
        }

        @Test
        @DisplayName("A card that left exile and was exiled again doesn't return with its first exile's source")
        void cardExiledAgainDoesNotReturn() {
            Permanent source = addPermanent(player1Id, createEnchantment("Source"));
            Card exiledCard = createCreature("Grizzly Bears");
            gd.addToExile(player2Id, exiledCard);
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(exiledCard, player2Id));
            gd.removeFromExile(exiledCard.getId());
            gd.addToExile(player2Id, exiledCard);

            prs.removePermanentToHand(gd, source);

            assertThat(gd.findExiledCard(exiledCard.getId())).isNotNull();
            verifyNoInteractions(battlefieldEntryBatchSupport);
        }

        @Test
        @DisplayName("A card its source's leaves ability would return stays exiled when the source leaves without that ability")
        void linkedReturnNeedsTheLeavesAbility() {
            Permanent source = addPermanent(player1Id, createEnchantment("Copy without the ability"));
            Card exiledCard = createCreature("Grizzly Bears");
            gd.addToExile(player2Id, exiledCard);
            gd.addExileReturnOnPermanentLeave(source.getId(),
                    new PendingExileReturn(exiledCard, player2Id).throughLeavesAbility(true));

            prs.removePermanentToHand(gd, source);

            assertThat(gd.findExiledCard(exiledCard.getId())).isNotNull();
            verifyNoInteractions(battlefieldEntryBatchSupport, triggeredAbilityStackService);
        }

        @Test
        @DisplayName("Exiled card returns tapped when returnTapped is true (Realm Razer)")
        void exileReturnTappedOnLeave() {
            Permanent source = addPermanent(player1Id, createCreature("Realm Razer"));
            stubGraveyardForCreature(source, player1Id);

            Card exiledCard = createCreature("Grizzly Bears");
            gd.addToExile(player2Id, exiledCard);
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(exiledCard, player2Id, true));

            prs.removePermanentToGraveyard(gd, source);

            verify(battlefieldEntryBatchSupport).begin(eq(gd), argThat(cards -> cards.size() == 1
                    && cards.getFirst().card() == exiledCard && cards.getFirst().tapped()));
        }

        @Test
        @DisplayName("Every pending return for a source is processed when it leaves (Realm Razer mass exile)")
        void multipleExileReturnsOnLeave() {
            Permanent source = addPermanent(player1Id, createCreature("Realm Razer"));
            stubGraveyardForCreature(source, player1Id);

            Card land1 = createCreature("Forest");
            Card land2 = createCreature("Mountain");
            gd.addToExile(player1Id, land1);
            gd.addToExile(player2Id, land2);
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(land1, player1Id, true));
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(land2, player2Id, true));

            prs.removePermanentToGraveyard(gd, source);

            assertThat(gd.exileReturnOnPermanentLeave).doesNotContainKey(source.getId());
            verifyReturnedTogether(land1, land2);
        }

        @Test
        @DisplayName("An Equipment put into the graveyard reports becoming unattached; its sacrifice trigger resolves later")
        void sacrificeOnUnattachWhenEquipmentRemoved() {
            Permanent creature = addPermanent(player1Id, createCreature("Grizzly Bears"));
            Permanent equipment = addPermanent(player1Id, createEquipmentWithSacrificeOnUnattach("Grafted Exoskeleton"));
            equipment.setAttachedTo(creature.getId());
            lenient().when(gameQueryService.isArtifact(gd, equipment)).thenReturn(true);
            lenient().when(gameQueryService.isArtifact(equipment)).thenReturn(true);
            when(graveyardService.addCardToGraveyard(eq(gd), eq(player1Id), any(Card.class),
                    eq(Zone.BATTLEFIELD), any(UUID.class), any(Permanent.class), eq(false))).thenReturn(true);

            prs.removePermanentToGraveyard(gd, equipment);

            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(equipment);
            verify(graveyardService).addCardToGraveyard(eq(gd), eq(player1Id), eq(equipment.getOriginalCard()),
                    eq(Zone.BATTLEFIELD), eq(player1Id), samePermanent(equipment), eq(false));
            verify(unattachTriggerSupport).triggerDestroyOnUnattachIfNeeded(
                    eq(gd), samePermanent(equipment), eq(creature.getId()), eq(player1Id));
            // "Sacrifice that permanent" is a triggered ability, so the creature is still here until it resolves.
            assertThat(gd.playerBattlefields.get(player1Id)).contains(creature);
        }
    }

    @Nested
    @DisplayName("removePermanentToHand")
    class RemovePermanentToHand {

        @Test
        @DisplayName("Removes permanent from battlefield and adds card to owner's hand")
        void removesToHand() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));

            boolean result = prs.removePermanentToHand(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            assertThat(gd.playerHands.get(player1Id))
                    .anyMatch(c -> c.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Records the permanent's controller when it leaves the battlefield")
        void recordsControllerWhenPermanentLeaves() {
            gd.activePlayerId = player1Id;
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));

            prs.removePermanentToHand(gd, bears);

            assertThat(DepartureHistory.departures(gd.turnHistory()).map(ZoneChangeEvent::controllerId))
                    .containsExactly(player1Id);
        }

        @Test
        @DisplayName("Returns false when permanent is not on any battlefield")
        void returnsFalseWhenNotOnBattlefield() {
            Permanent bears = new Permanent(createCreature("Grizzly Bears"));

            boolean result = prs.removePermanentToHand(gd, bears);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Permanent with exileIfLeavesBattlefield is exiled instead of returning to hand")
        void exileReplacementExileIfLeaves() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            bears.setExileIfLeavesBattlefield(true);

            boolean result = prs.removePermanentToHand(gd, bears);

            assertThat(result).isFalse();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            assertThat(gd.playerHands.get(player1Id))
                    .noneMatch(c -> c.getName().equals("Grizzly Bears"));
            verify(exileService).exileCard(gd, player1Id, bears.getOriginalCard());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("exiled instead of returning to hand")));
        }

        @Test
        @DisplayName("An exile-instead-of-dying effect does NOT redirect bounce to exile")
        void exileInsteadOfDieDoesNotAffectBounce() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPermanent("Test",
                    null, player1Id, new com.github.laxika.magicalvibes.model.effect.MarkTargetCreatureExileInsteadOfDieThisTurnEffect(),
                    bears.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

            prs.removePermanentToHand(gd, bears);

            assertThat(gd.playerHands.get(player1Id))
                    .anyMatch(c -> c.getName().equals("Grizzly Bears"));
            assertThat(gd.getPlayerExiledCards(player1Id))
                    .noneMatch(c -> c.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Stolen creature returns to original owner's hand")
        void stolenCreatureReturnsToOriginalOwner() {
            Permanent stolen = addPermanent(player1Id, createCreature("Grizzly Bears"));
            gd.stolenCreatures.put(stolen.getId(), player2Id);

            prs.removePermanentToHand(gd, stolen);

            assertThat(gd.playerHands.get(player2Id))
                    .anyMatch(c -> c.getName().equals("Grizzly Bears"));
            assertThat(gd.playerHands.get(player1Id))
                    .noneMatch(c -> c.getName().equals("Grizzly Bears"));
            assertThat(gd.stolenCreatures).doesNotContainKey(stolen.getId());
        }

        @Test
        @DisplayName("Uses the card owner when no stolen-permanent record exists")
        void usesCardOwnerWhenOwnershipRecordIsAbsent() {
            Card card = createCreature("Grizzly Bears");
            card.setOwnerId(player2Id);
            Permanent permanent = addPermanent(player1Id, card);

            prs.removePermanentToHand(gd, permanent);

            assertThat(gd.playerHands.get(player2Id))
                    .anyMatch(c -> c.getName().equals("Grizzly Bears"));
            assertThat(gd.playerHands.get(player1Id))
                    .noneMatch(c -> c.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("Exiled card returns to battlefield when source permanent is bounced")
        void exileReturnOnLeave() {
            Permanent source = addPermanent(player1Id, createCreature("Serra Angel"));

            Card exiledCard = createCreature("Grizzly Bears");
            gd.addToExile(player2Id, exiledCard);
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(exiledCard, player2Id));

            prs.removePermanentToHand(gd, source);

            assertThat(gd.exileReturnOnPermanentLeave).doesNotContainKey(source.getId());
            verifyReturnedTogether(exiledCard);
        }

        @Test
        @DisplayName("Ends the floating effects on a permanent as it leaves, keeping them as its last-known information")
        void endsFloatingEffectsOnTheDepartingPermanent() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            var cantAttack = gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, player2Id,
                    new CantAttackThisTurnEffect(Subjects.target()), bears.getId(), Duration.UNTIL_END_OF_TURN));

            prs.removePermanentToHand(gd, bears);

            assertThat(gd.floatingEffects).doesNotContain(cantAttack);
            assertThat(gd.departedPermanentEffects.get(bears.getId())).containsExactly(cantAttack);
        }

        @Test
        @DisplayName("Ends a departing source's until-it-leaves effects but not its until-end-of-turn ones")
        void endsOnlyTheSourcesUntilItLeavesEffects() {
            Permanent source = addPermanent(player1Id, createEnchantment("Leaving source"));
            Permanent victim = addPermanent(player2Id, createCreature("Victim"));
            var untilLeaves = gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Leaving source",
                    source.getId(), player1Id, new CantAttackThisTurnEffect(Subjects.target()), victim.getId(),
                    Duration.UNTIL_SOURCE_LEAVES));
            var untilEndOfTurn = gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Leaving source",
                    source.getId(), player1Id, new CantAttackThisTurnEffect(Subjects.target()), victim.getId(),
                    Duration.UNTIL_END_OF_TURN));

            prs.removePermanentToHand(gd, source);

            assertThat(gd.floatingEffects).doesNotContain(untilLeaves).contains(untilEndOfTurn);
        }

        @Test
        @DisplayName("Bounced token reaches its owner's hand until state-based actions")
        void bouncedTokenReachesHandUntilStateBasedActions() {
            Card tokenCard = createCreature("Saproling");
            tokenCard.setToken(true);
            Permanent token = addPermanent(player1Id, tokenCard);

            boolean result = prs.removePermanentToHand(gd, token);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(token);
            assertThat(gd.playerHands.get(player1Id)).containsExactly(tokenCard);
        }

    }

    @Nested
    @DisplayName("removePermanentToExile")
    class RemovePermanentToExile {

        @Test
        @DisplayName("Removes permanent from battlefield and adds card to exile zone")
        void removesToExile() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));

            boolean result = prs.removePermanentToExile(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            verify(exileService).exileCard(gd, player1Id, bears.getOriginalCard());
        }

        @Test
        @DisplayName("Ends source-controlled exile play permissions when source leaves")
        void endsSourceControlledExilePlayPermissionsWhenSourceLeaves() {
            Permanent source = addPermanent(player1Id, createCreature("Source"));
            UUID exiledCardId = UUID.randomUUID();
            gd.grantExilePlayPermission(exiledCardId, new ExilePlayPermissionEffect(player1Id), source.getId(),
                    player1Id, Duration.WHILE_SOURCE_CONTROLLED);

            prs.removePermanentToExile(gd, source);

            assertThat(gd.exilePlayPermissionHolders()).doesNotContainKey(exiledCardId);
        }

        @Test
        @DisplayName("Returns false when permanent is not on any battlefield")
        void returnsFalseWhenNotOnBattlefield() {
            Permanent bears = new Permanent(createCreature("Grizzly Bears"));

            boolean result = prs.removePermanentToExile(gd, bears);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Stolen creature goes to original owner's exile zone")
        void stolenCreatureGoesToOriginalOwnersExile() {
            Permanent stolen = addPermanent(player1Id, createCreature("Grizzly Bears"));
            gd.stolenCreatures.put(stolen.getId(), player2Id);

            prs.removePermanentToExile(gd, stolen);

            verify(exileService).exileCard(gd, player2Id, stolen.getOriginalCard());
            verify(exileService, never()).exileCard(eq(gd), eq(player1Id), any(Card.class));
            assertThat(gd.stolenCreatures).doesNotContainKey(stolen.getId());
        }

        @Test
        @DisplayName("An exiled Equipment reports becoming unattached; its sacrifice trigger resolves later")
        void sacrificeOnUnattachWhenEquipmentExiled() {
            Permanent creature = addPermanent(player1Id, createCreature("Grizzly Bears"));
            Permanent equipment = addPermanent(player1Id, createEquipmentWithSacrificeOnUnattach("Grafted Exoskeleton"));
            equipment.setAttachedTo(creature.getId());

            prs.removePermanentToExile(gd, equipment);

            verify(exileService).exileCard(gd, player1Id, equipment.getOriginalCard());
            verify(unattachTriggerSupport).triggerDestroyOnUnattachIfNeeded(
                    eq(gd), samePermanent(equipment), eq(creature.getId()), eq(player1Id));
            // "Sacrifice that permanent" is a triggered ability, so the creature is still here until it resolves.
            assertThat(gd.playerBattlefields.get(player1Id)).contains(creature);
        }

        @Test
        @DisplayName("Exiled card returns to battlefield when source permanent is exiled")
        void exileReturnOnLeave() {
            Permanent source = addPermanent(player1Id, createCreature("Serra Angel"));

            Card exiledCard = createCreature("Grizzly Bears");
            gd.addToExile(player2Id, exiledCard);
            gd.addExileReturnOnPermanentLeave(source.getId(), new PendingExileReturn(exiledCard, player2Id));

            prs.removePermanentToExile(gd, source);

            assertThat(gd.exileReturnOnPermanentLeave).doesNotContainKey(source.getId());
            verifyReturnedTogether(exiledCard);
        }
    }

    @Nested
    @DisplayName("tryDestroyPermanent")
    class TryDestroyPermanent {

        @Test
        @DisplayName("Destroys a normal permanent and sends it to graveyard")
        void destroysNormalPermanent() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            when(gameQueryService.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).thenReturn(false);
            stubGraveyardForCreature(bears, player1Id);

            boolean result = prs.tryDestroyPermanent(gd, bears);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            verify(graveyardService).addCardToGraveyard(eq(gd), eq(player1Id), eq(bears.getOriginalCard()),
                    eq(Zone.BATTLEFIELD), eq(player1Id), samePermanent(bears), eq(false));
            verify(auraAttachmentService).removeOrphanedAuras(eq(gd), any());
        }

        @Test
        @DisplayName("Indestructible permanent is not destroyed")
        void indestructibleSurvives() {
            Permanent golem = addPermanent(player1Id, createIndestructibleCreature("Indestructible Golem"));
            when(gameQueryService.hasKeyword(gd, golem, Keyword.INDESTRUCTIBLE)).thenReturn(true);

            boolean result = prs.tryDestroyPermanent(gd, golem);

            assertThat(result).isFalse();
            assertThat(gd.playerBattlefields.get(player1Id)).contains(golem);
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any(Card.class), any(), any(), any(Permanent.class), anyBoolean());
        }

        @Test
        @DisplayName("Indestructible is logged when destruction is prevented")
        void indestructibleIsLogged() {
            Permanent golem = addPermanent(player1Id, createIndestructibleCreature("Indestructible Golem"));
            when(gameQueryService.hasKeyword(gd, golem, Keyword.INDESTRUCTIBLE)).thenReturn(true);

            prs.tryDestroyPermanent(gd, golem);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("Indestructible Golem") && logEntry.plainText().contains("indestructible")));
        }

        @Test
        @DisplayName("Permanent with regeneration shield survives destruction")
        void regenerationPreventsDestruction() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            when(gameQueryService.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).thenReturn(false);
            when(graveyardService.destructionReplacementOptions(gd, bears, true, true))
                    .thenReturn(java.util.Map.of("PLAIN", com.github.laxika.magicalvibes.model.text.GameText.plain("Regenerate without an additional effect")));
            when(graveyardService.tryReplaceDestruction(gd, bears, true)).thenReturn(true);

            boolean result = prs.tryDestroyPermanent(gd, bears);

            assertThat(result).isFalse();
            assertThat(gd.playerBattlefields.get(player1Id)).contains(bears);
        }

        @Test
        @DisplayName("cannotBeRegenerated flag bypasses regeneration")
        void cannotBeRegeneratedBypassesRegeneration() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            when(gameQueryService.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).thenReturn(false);
            stubGraveyardForCreature(bears, player1Id);

            boolean result = prs.tryDestroyPermanent(gd, bears, true);

            assertThat(result).isTrue();
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(bears);
            verify(graveyardService).destructionReplacementOptions(gd, bears, false, true);
        }

        @Test
        @DisplayName("cannotBeRegenerated still respects indestructible")
        void cannotBeRegeneratedStillRespectsIndestructible() {
            Permanent golem = addPermanent(player1Id, createIndestructibleCreature("Indestructible Golem"));
            when(gameQueryService.hasKeyword(gd, golem, Keyword.INDESTRUCTIBLE)).thenReturn(true);

            boolean result = prs.tryDestroyPermanent(gd, golem, true);

            assertThat(result).isFalse();
            assertThat(gd.playerBattlefields.get(player1Id)).contains(golem);
        }
    }

    @Nested
    @DisplayName("removeCardFromGraveyardById")
    class RemoveCardFromGraveyardById {

        @Test
        @DisplayName("Removes card from graveyard by its ID")
        void removesCardFromGraveyard() {
            Card bears = createCreature("Grizzly Bears");
            gd.playerGraveyards.get(player1Id).add(bears);

            prs.removeCardFromGraveyardById(gd, bears.getId());

            assertThat(gd.playerGraveyards.get(player1Id))
                    .noneMatch(c -> c.getName().equals("Grizzly Bears"));
        }

        @Test
        @DisplayName("No-op when card is not in any graveyard")
        void noOpWhenNotInGraveyard() {
            UUID fakeId = UUID.randomUUID();
            int sizeP1 = gd.playerGraveyards.get(player1Id).size();
            int sizeP2 = gd.playerGraveyards.get(player2Id).size();

            prs.removeCardFromGraveyardById(gd, fakeId);

            assertThat(gd.playerGraveyards.get(player1Id)).hasSize(sizeP1);
            assertThat(gd.playerGraveyards.get(player2Id)).hasSize(sizeP2);
        }
    }

    @Nested
    @DisplayName("completeGraveyardDeparture")
    class CompleteGraveyardDeparture {

        @Test
        @DisplayName("Reports the card leaving the graveyard")
        void reportsDeparture() {
            Card bears = createCreature("Grizzly Bears");

            prs.completeGraveyardDeparture(gd, player1Id, bears);

            verify(graveyardService).notifyCardLeftGraveyard(gd, player1Id, bears);
        }
    }

    @Nested
    @DisplayName("Permanent leave batches")
    class PermanentLeaveBatches {

        private final List<Integer> matchedBatchSizes = new ArrayList<>();
        private final List<Set<UUID>> snapshotsAtMatch = new ArrayList<>();

        @BeforeEach
        void listen() {
            gd.setRulesEventListener((game, batch) -> {
                matchedBatchSizes.add(batch.events().size());
                snapshotsAtMatch.add(Set.copyOf(game.leavingTogether.keySet()));
            });
        }

        private void leave(Card card) {
            gd.rulesEvents.arrived(card, player1Id, Zone.EXILE);
        }

        @Test
        @DisplayName("Outside a simultaneous event, a leave batch is matched on its own as it ends, with its snapshots")
        void leaveBatchOutsideSimultaneousEventIsIsolated() {
            Permanent leaving = new Permanent(createCreature("Leaving"));
            gd.rulesEvents.beginBatch();
            leave(new Card());

            prs.beginPermanentLeaveBatch(gd);
            leave(leaving.getCard());
            gd.leavingTogether.put(leaving.getId(),
                    new DepartureSnapshot(leaving, player1Id, true, Map.of(), List.of()));
            prs.endPermanentLeaveBatch(gd);
            gd.leavingTogether.clear();

            assertThat(matchedBatchSizes).containsExactly(1);
            assertThat(snapshotsAtMatch).containsExactly(Set.of(leaving.getId()));
            assertThat(gd.rulesEvents.isBatchOpen()).isTrue();

            gd.rulesEvents.endBatch();

            assertThat(matchedBatchSizes).containsExactly(1, 1);
        }

        @Test
        @DisplayName("Inside a simultaneous event, a leave batch joins its batch and its snapshots are published when it is matched")
        void leaveBatchJoinsSimultaneousEventAndHoldsItsSnapshots() {
            Permanent leaving = new Permanent(createCreature("Leaving"));
            gd.beginSimultaneousEventBatch();
            leave(new Card());

            prs.beginPermanentLeaveBatch(gd);
            leave(leaving.getCard());
            gd.leavingTogether.put(leaving.getId(),
                    new DepartureSnapshot(leaving, player1Id, true, Map.of(), List.of()));
            prs.endPermanentLeaveBatch(gd);
            gd.leavingTogether.clear();

            assertThat(matchedBatchSizes).isEmpty();
            assertThat(gd.permanentLeaveBatchJoined).isFalse();

            leave(new Card());
            gd.endSimultaneousEventBatch();

            assertThat(matchedBatchSizes).containsExactly(3);
            assertThat(snapshotsAtMatch).containsExactly(Set.of(leaving.getId()));
            assertThat(gd.leavingTogether).isEmpty();
            assertThat(gd.rulesEvents.isBatchOpen()).isFalse();
        }

        @Test
        @DisplayName("Inside an isolated batch within a simultaneous event, a leave batch stays isolated")
        void leaveBatchInsideIsolatedBatchOfSimultaneousEventIsIsolated() {
            gd.beginSimultaneousEventBatch();
            gd.rulesEvents.beginIsolatedBatch();

            prs.beginPermanentLeaveBatch(gd);
            leave(new Card());
            prs.endPermanentLeaveBatch(gd);

            assertThat(matchedBatchSizes).containsExactly(1);

            gd.rulesEvents.endIsolatedBatch();
            gd.endSimultaneousEventBatch();

            assertThat(matchedBatchSizes).containsExactly(1);
            assertThat(gd.rulesEvents.isBatchOpen()).isFalse();
        }
    }

    @Nested
    @DisplayName("exileIfLeavesBattlefieldApplies")
    class ExileIfLeavesBattlefieldApplies {

        @Test
        @DisplayName("A resolving effect's exile replacement applies even after the permanent lost all its abilities")
        void resolvingEffectReplacementSurvivesAbilityLoss() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            bears.setExileIfLeavesBattlefield(true);
            lenient().when(gameQueryService.hasLostAllAbilities(gd, bears)).thenReturn(true);

            assertThat(prs.exileIfLeavesBattlefieldApplies(gd, bears)).isTrue();
        }

        @Test
        @DisplayName("The permanent's own exile ability applies while the layer system leaves it on the permanent")
        void ownAbilityApplies() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            when(gameQueryService.currentStaticEffectsOfType(gd, bears, ExileIfLeavesBattlefieldEffect.class))
                    .thenReturn(List.of(new ExileIfLeavesBattlefieldEffect()));

            assertThat(prs.exileIfLeavesBattlefieldApplies(gd, bears)).isTrue();
        }

        @Test
        @DisplayName("Without the replacement or the ability nothing is exiled")
        void neitherApplies() {
            Permanent bears = addPermanent(player1Id, createCreature("Grizzly Bears"));
            when(gameQueryService.currentStaticEffectsOfType(gd, bears, ExileIfLeavesBattlefieldEffect.class))
                    .thenReturn(List.of());

            assertThat(prs.exileIfLeavesBattlefieldApplies(gd, bears)).isFalse();
        }
    }
}
