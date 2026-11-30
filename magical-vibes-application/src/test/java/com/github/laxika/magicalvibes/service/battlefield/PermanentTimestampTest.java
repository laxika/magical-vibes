package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.AttachTargetToSourcePermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.normalfx.AttachTargetToSourcePermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnattachTriggerSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * CR 613.7 timestamp infrastructure: permanents are stamped when they enter a battlefield,
 * re-stamped when they become attached (CR 613.7e), NOT re-stamped on control changes
 * (CR 613.7c), and the counter/stamps survive the AI simulation deep copy.
 */
@ExtendWith(MockitoExtension.class)
class PermanentTimestampTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private com.github.laxika.magicalvibes.service.input.PlayerInputService playerInputService;
    @Mock private PermanentCopierService permanentCopierService;
    @Mock private com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService predicateEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport permanentCounterSupport;
    @Mock private com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.BecomeDayAsEntersEffectHandler becomeDayAsEntersEffectHandler;
    @Mock private AsEntersInteractionService asEntersInteractionService;
    @Mock private EtbTriggerService etbTriggerService;
    @Mock private UnattachTriggerSupport unattachTriggerSupport;
    @Mock private DurationClock durationClock;
    @Mock private AsEntersDiscardSupport asEntersDiscardSupport;
    @Mock private PreEntryChoiceSupport preEntryChoiceSupport;
    @Mock private com.github.laxika.magicalvibes.service.aura.AuraAttachmentService auraAttachmentService;
    @Mock private CreatureControlService creatureControlService;

    private BattlefieldEntryService battlefieldEntryService;
    private EquipSupport equipSupport;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        BattlefieldPlacementService placementService = new BattlefieldPlacementService(
                gameQueryService, gameLogService, playerInputService, permanentCopierService,
                amountEvaluationService, conditionEvaluationService,
                predicateEvaluationService, permanentCounterSupport, graveyardService,
                permanentRemovalService, becomeDayAsEntersEffectHandler);
        org.springframework.test.util.ReflectionTestUtils.setField(
                placementService, "asEntersDiscardSupport", asEntersDiscardSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(
                placementService, "preEntryChoiceSupport", preEntryChoiceSupport);
        battlefieldEntryService = new BattlefieldEntryService(
                placementService, asEntersInteractionService, etbTriggerService);
        equipSupport = new EquipSupport(gameQueryService, gameLogService, permanentRemovalService,
                predicateEvaluationService, unattachTriggerSupport,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers.class),
                durationClock, auraAttachmentService, creatureControlService);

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
        lenient().when(gameQueryService.withFreshQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.resolveGatherSpecimensController(any(), any()))
                .thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(gameQueryService.resolveTokenCreationController(any(), any(), anyBoolean()))
                .thenAnswer(invocation -> invocation.getArgument(1));
    }

    @Nested
    @DisplayName("Battlefield entry stamping")
    class EntryStamping {

        @Test
        @DisplayName("A permanent is stamped with a fresh timestamp as it enters the battlefield")
        void entryStampsTimestamp() {
            Permanent bears = createCreature("Grizzly Bears");

            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, bears);

            assertThat(bears.getTimestamp()).isPositive();
            assertThat(bears.getTimestamp()).isEqualTo(gd.timestampCounter);
        }

        @Test
        @DisplayName("Later entries get strictly greater timestamps, across battlefields")
        void laterEntriesGetGreaterTimestamps() {
            Permanent first = createCreature("Grizzly Bears");
            Permanent second = createCreature("Coral Merfolk");
            Permanent third = createCreature("Raging Goblin");

            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, first);
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player2Id, second);
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, third);

            assertThat(first.getTimestamp()).isLessThan(second.getTimestamp());
            assertThat(second.getTimestamp()).isLessThan(third.getTimestamp());
        }
    }

    @Nested
    @DisplayName("Re-stamp on attach (CR 613.7e)")
    class AttachRestamp {

        @Test
        @DisplayName("An attachment gets a fresh timestamp when it becomes attached")
        void attachRestampsTimestamp() {
            AttachTargetToSourcePermanentEffectHandler handler =
                    new AttachTargetToSourcePermanentEffectHandler(gameQueryService, gameLogService, equipSupport,
                            durationClock);
            Permanent equipment = createEquipment("Darksteel Axe");
            Permanent creature = createCreature("Grizzly Bears");
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, equipment);
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, creature);
            long stampBeforeAttach = equipment.getTimestamp();

            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, creature.getCard(),
                    player1Id, "attach", List.of(new AttachTargetToSourcePermanentEffect()),
                    equipment.getId(), creature.getId());
            when(gameQueryService.findPermanentById(gd, equipment.getId())).thenReturn(equipment);
            when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);
            when(gameQueryService.isCreature(gd, equipment)).thenReturn(false);
            when(gameQueryService.hasEffectiveSubtype(gd, equipment, CardSubtype.EQUIPMENT)).thenReturn(true);
            when(gameQueryService.isCreature(gd, creature)).thenReturn(true);
            handler.resolve(gd, entry, new AttachTargetToSourcePermanentEffect());

            assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
            assertThat(equipment.getTimestamp()).isGreaterThan(stampBeforeAttach);
            assertThat(equipment.getTimestamp()).isGreaterThan(creature.getTimestamp());
            assertThat(equipment.getTimestamp()).isEqualTo(gd.timestampCounter);
        }

        @Test
        @DisplayName("The attach verb re-stamps an attachment that moves and leaves one already attached there alone")
        void attachVerbRestampsOnlyARealMove() {
            Permanent equipment = createEquipment("Darksteel Axe");
            Permanent creature = createCreature("Grizzly Bears");
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, equipment);
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, creature);
            long stampBeforeAttach = equipment.getTimestamp();
            when(gameQueryService.hasEffectiveSubtype(gd, equipment, CardSubtype.EQUIPMENT)).thenReturn(true);

            assertThat(equipSupport.attach(gd, equipment, creature.getId())).isTrue();
            long stampAfterAttach = equipment.getTimestamp();
            assertThat(stampAfterAttach).isGreaterThan(stampBeforeAttach);

            assertThat(equipSupport.attach(gd, equipment, creature.getId())).isFalse();
            assertThat(equipment.getTimestamp()).isEqualTo(stampAfterAttach);
            assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
        }
    }

    @Nested
    @DisplayName("Control changes do not re-stamp (CR 613.7c)")
    class ControlChangeKeepsTimestamp {

        @Test
        @DisplayName("Stealing a permanent moves it between battlefields without changing its timestamp")
        void stealKeepsTimestamp() {
            CreatureControlService controlService =
                    new CreatureControlService(gameLogService, gameQueryService);
            org.springframework.test.util.ReflectionTestUtils.setField(controlService, "durationClock", durationClock);
            Permanent bears = createCreature("Grizzly Bears");
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player2Id, bears);
            long entryStamp = bears.getTimestamp();

            controlService.applyControlEffect(gd, player1Id, bears,
                    new GainControlOfTargetEffect(Duration.UNTIL_END_OF_TURN),
                    Duration.UNTIL_END_OF_TURN, null, "Threaten");

            assertThat(gd.playerBattlefields.get(player1Id)).contains(bears);
            assertThat(bears.getTimestamp()).isEqualTo(entryStamp);
        }
    }

    @Nested
    @DisplayName("Battlefield-list stamping (GameData.newBattlefieldList)")
    class BattlefieldListStamping {

        @Test
        @DisplayName("Direct insertions are stamped in insertion order, across battlefields")
        void directInsertionsAreStampedInOrder() {
            List<Permanent> p1Battlefield = gd.newBattlefieldList();
            List<Permanent> p2Battlefield = gd.newBattlefieldList();
            Permanent first = createCreature("Grizzly Bears");
            Permanent second = createCreature("Coral Merfolk");
            Permanent third = createCreature("Raging Goblin");

            p1Battlefield.add(first);
            p2Battlefield.add(second);
            p1Battlefield.add(third);

            assertThat(first.getTimestamp()).isPositive();
            assertThat(first.getTimestamp()).isLessThan(second.getTimestamp());
            assertThat(second.getTimestamp()).isLessThan(third.getTimestamp());
        }

        @Test
        @DisplayName("Re-inserting an already-stamped permanent keeps its stamp (CR 613.7c move)")
        void reinsertionKeepsStamp() {
            List<Permanent> p1Battlefield = gd.newBattlefieldList();
            List<Permanent> p2Battlefield = gd.newBattlefieldList();
            Permanent bears = createCreature("Grizzly Bears");
            p1Battlefield.add(bears);
            long stamp = bears.getTimestamp();

            p1Battlefield.remove(bears);
            p2Battlefield.add(bears);

            assertThat(bears.getTimestamp()).isEqualTo(stamp);
        }
    }

    @Nested
    @DisplayName("Copy semantics")
    class CopySemantics {

        @Test
        @DisplayName("The Permanent copy constructor preserves the timestamp")
        void permanentCopyPreservesTimestamp() {
            Permanent bears = createCreature("Grizzly Bears");
            bears.setTimestamp(42L);

            Permanent copy = new Permanent(bears);

            assertThat(copy.getTimestamp()).isEqualTo(42L);
        }

        @Test
        @DisplayName("GameData.simulationCopy preserves the timestamp counter and permanent stamps")
        void simulationCopyPreservesCounter() {
            Permanent bears = createCreature("Grizzly Bears");
            battlefieldEntryService.putPermanentOntoBattlefield(gd, player1Id, bears);
            long counter = gd.timestampCounter;

            GameData copy = gd.simulationCopy();

            assertThat(copy.timestampCounter).isEqualTo(counter);
            assertThat(copy.playerBattlefields.get(player1Id).getFirst().getTimestamp())
                    .isEqualTo(bears.getTimestamp());
            // The copy's next timestamp continues after the original's, not from zero.
            assertThat(copy.nextTimestamp()).isEqualTo(counter + 1);
        }
    }

    private Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private Permanent createCreature(String name) {
        Card card = createCard(name);
        card.setType(CardType.CREATURE);
        return new Permanent(card);
    }

    private Permanent createEquipment(String name) {
        Card card = createCard(name);
        card.setType(CardType.ARTIFACT);
        card.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        return new Permanent(card);
    }
}
