package com.github.laxika.magicalvibes.service.aura;

import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.anyBoolean;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.testutil.TestDepartures;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnattachTriggerSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuraAttachmentServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private DurationClock durationClock;
    @Mock private CreatureControlService creatureControlService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private UnattachTriggerSupport unattachTriggerSupport;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private ObjectProvider<PermanentRemovalService> permanentRemovalServiceProvider;
    @Mock private PermanentRemovalService permanentRemovalService;

    @InjectMocks private AuraAttachmentService service;

    private static final MoveOutcome GRAVEYARD = TestDepartures.outcome(Destination.graveyard());

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        ActiveStaticEffectStubs.stub(gameQueryService, mock(ConditionEvaluationService.class));
        org.mockito.Mockito.lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<java.util.function.Supplier<?>>getArgument(1).get());
        org.mockito.Mockito.lenient().when(gameQueryService.hasEffectiveSubtype(any(), any(), any()))
                .thenAnswer(invocation -> ((Permanent) invocation.getArgument(1)).getCard()
                        .getSubtypes().contains(invocation.getArgument(2)));
        // A swept Aura's last-known card is its printed card: no type-changing effects in these tests.
        org.mockito.Mockito.lenient().when(permanentRemovalServiceProvider.getObject()).thenReturn(permanentRemovalService);
        org.mockito.Mockito.lenient().when(permanentRemovalService.snapshotEffectivePermanentCard(any(), any()))
                .thenAnswer(invocation -> ((Permanent) invocation.getArgument(1)).getCard());
        TestDepartures.withoutReplacements(permanentRemovalService);
        org.mockito.Mockito.lenient().when(permanentRemovalService.placeDeparted(any(), any(), any(), any(), any(),
                eq(GRAVEYARD), anyBoolean())).thenReturn(true);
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
    }

    // ===== removeOrphanedAuras — Aura behavior =====

    @Nested
    @DisplayName("removeOrphanedAuras - Aura behavior")
    class OrphanedAuras {

        @Test
        @DisplayName("Aura goes to graveyard when enchanted creature is destroyed")
        void auraGoesToGraveyardWhenCreatureDestroyed() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent aura = createAura("Holy Strength");
            aura.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(aura);
            verify(permanentRemovalService).placeDeparted(
                    gd, aura, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
        }

        @Test
        @DisplayName("Unattached Aura on the battlefield goes to the graveyard")
        void unattachedAuraGoesToGraveyard() {
            Permanent aura = createAura("Errantry");
            gd.playerBattlefields.get(player1Id).add(aura);
            var result = service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(aura);
            assertThat(result.removals()).containsExactly(
                    new AuraAttachmentService.OrphanedAuraRemoval(player1Id, aura));
            verify(permanentRemovalService).placeDeparted(
                    gd, aura, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
        }

        @Test
        @DisplayName("Every orphaned Aura goes to the graveyard, those after the first and around a kept one too")
        void sweepKeepsGoingAfterItsFirstRemoval() {
            Permanent first = createAura("Errantry");
            Permanent kept = createAura("Holy Strength");
            kept.setAttachedTo(player2Id);
            Permanent second = createAura("Holy Strength");
            second.setAttachedTo(UUID.randomUUID());
            gd.playerBattlefields.get(player1Id).addAll(List.of(first, kept, second));

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(kept);
            verify(permanentRemovalService).placeDeparted(
                    gd, first, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
            verify(permanentRemovalService).placeDeparted(
                    gd, second, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
        }

        @Test
        @DisplayName("Aura left for the state-based departure batch stays on the battlefield and is listed for it")
        void auraLeftForDepartureBatchStaysAndIsListed() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent aura = createAura("Holy Strength");
            aura.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player1Id).add(aura);

            var result = service.removeOrphanedAuras(gd, permanent -> permanent == aura);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(aura);
            assertThat(result.anyChange()).isFalse();
            verify(permanentRemovalService, never()).placeDeparted(
                    any(), any(), any(), any(), any(), any(), anyBoolean());
            assertThat(service.aurasPutIntoGraveyardByAttachmentSweeps(gd)).containsExactly(aura);
        }

        @Test
        @DisplayName("Unattached Aura awaiting a day/night attachment choice stays on the battlefield")
        void dayNightAuraAwaitingAttachmentIsNotRemoved() {
            Permanent aura = createAura("Curse of Leeches");
            gd.playerBattlefields.get(player1Id).add(aura);
            var context = new PermanentChoiceContext.DayNightTransformAttachment(aura.getId(), player1Id);
            gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(
                    player1Id, List.of(), List.of(player1Id, player2Id), context, "Choose a player"));

            var result = service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(aura);
            assertThat(result.anyChange()).isFalse();
            verify(permanentRemovalService, never()).placeDeparted(
                    gd, aura, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
        }

        @Test
        @DisplayName("Multiple auras on same creature all go to graveyard when creature dies")
        void multipleAurasRemovedWhenCreatureDies() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent aura1 = createAura("Holy Strength");
            aura1.setAttachedTo(deadCreatureId);
            Permanent aura2 = createAura("Holy Strength");
            aura2.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player1Id).add(aura1);
            gd.playerBattlefields.get(player1Id).add(aura2);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
            verify(permanentRemovalService).placeDeparted(
                    gd, aura1, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
            verify(permanentRemovalService).placeDeparted(
                    gd, aura2, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
        }

        @Test
        @DisplayName("Aura from opponent goes to opponent's graveyard when creature dies")
        void opponentAuraGoesToOpponentGraveyard() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent aura = createAura("Holy Strength");
            aura.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player2Id).add(aura);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player2Id)).doesNotContain(aura);
            verify(permanentRemovalService).placeDeparted(
                    gd, aura, player2Id, player2Id, Destination.graveyard(), GRAVEYARD, false);
        }

        @Test
        @DisplayName("Aura attached to a valid creature is not removed")
        void auraNotRemovedWhenCreatureStillExists() {
            Permanent creature = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player1Id).add(creature);

            Permanent aura = createAura("Holy Strength");
            aura.setAttachedTo(creature.getId());
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(aura);
            assertThat(aura.getAttachedTo()).isEqualTo(creature.getId());
            verify(permanentRemovalService, never()).placeDeparted(
                    any(), any(), any(), any(), any(), any(), anyBoolean());
        }

        @Test
        @DisplayName("Game log describes a departed Aura host as an enchanted permanent")
        void gameLogRecordsAuraRemoval() {
            UUID departedLandId = UUID.randomUUID();
            Permanent aura = createAura("Blight");
            aura.setAttachedTo(departedLandId);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, departedLandId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Blight is put into the graveyard (enchanted permanent left the battlefield).")));
        }

        @Test
        @DisplayName("An orphaned Aura controlled by someone else goes to its owner's graveyard")
        void stolenOrphanedAuraGoesToOwnersGraveyard() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent aura = createOwnedAura("Holy Strength", player2Id);
            aura.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            verify(permanentRemovalService).placeDeparted(
                    gd, aura, player2Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
        }

        @Test
        @DisplayName("Player 1's aura on player 2's creature goes to player 1's graveyard")
        void crossPlayerAuraGoesToControllerGraveyard() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent aura = createAura("Holy Strength");
            aura.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            verify(permanentRemovalService).placeDeparted(
                    gd, aura, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);
        }
    }

    // ===== removeOrphanedAuras — Equipment behavior =====

    @Nested
    @DisplayName("removeOrphanedAuras - Equipment behavior")
    class OrphanedEquipment {

        @Test
        @DisplayName("Equipment stays on battlefield unattached when equipped creature is destroyed")
        void equipmentStaysOnBattlefieldWhenCreatureDestroyed() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent equipment = createEquipment("Darksteel Axe");
            equipment.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(equipment);
            assertThat(equipment.getAttachedTo()).isNull();
        }

        @Test
        @DisplayName("Game log records equipment becoming unattached")
        void gameLogRecordsEquipmentUnattached() {
            UUID deadCreatureId = UUID.randomUUID();
            Permanent equipment = createEquipment("Darksteel Axe");
            equipment.setAttachedTo(deadCreatureId);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Darksteel Axe becomes unattached (attached permanent left the battlefield).")));
        }

        @Test
        @DisplayName("Equipment remains attached when equipped creature survives")
        void equipmentStaysAttachedWhenCreatureSurvives() {
            Permanent creature = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player1Id).add(creature);

            Permanent equipment = createEquipment("Darksteel Axe");
            equipment.setAttachedTo(creature.getId());
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
        }

        @Test
        @DisplayName("An Aura that is also an Equipment goes to the graveyard when its creature is gone (CR 704.5m)")
        void auraThatIsAlsoAnEquipmentGoesToGraveyard() {
            Permanent aura = createAuraThatIsAnEquipment("Holy Strength");
            aura.setAttachedTo(UUID.randomUUID());
            gd.playerBattlefields.get(player1Id).add(aura);

            assertThat(service.aurasPutIntoGraveyardByAttachmentSweeps(gd)).containsExactly(aura);
            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Aura and equipment on same creature: aura goes to graveyard, equipment unattaches")
        void auraAndEquipmentOnSameCreature() {
            UUID deadCreatureId = UUID.randomUUID();

            Permanent aura = createAura("Holy Strength");
            aura.setAttachedTo(deadCreatureId);
            Permanent equipment = createEquipment("Darksteel Axe");
            equipment.setAttachedTo(deadCreatureId);

            gd.playerBattlefields.get(player1Id).add(aura);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, deadCreatureId)).thenReturn(null);

            service.removeOrphanedAuras(gd, candidate -> false);

            // Aura should be removed from battlefield
            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(aura);
            verify(permanentRemovalService).placeDeparted(
                    gd, aura, player1Id, player1Id, Destination.graveyard(), GRAVEYARD, false);

            // Equipment should stay on battlefield, unattached
            assertThat(gd.playerBattlefields.get(player1Id)).contains(equipment);
            assertThat(equipment.getAttachedTo()).isNull();
        }
    }

    @Nested
    @DisplayName("enforceAttachmentLegality - Aura legality (CR 704.5m)")
    class AuraAttachmentLegality {

        @Test
        @DisplayName("Aura is put into the graveyard when the enchanted permanent has protection from it")
        void auraEvictedWhenHostGainsProtection() {
            Permanent host = createCreature("White Knight");
            Permanent aura = createAura("Unholy Strength");
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, aura)).thenReturn(true);
            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(host);
            assertThat(result.anyChange()).isTrue();
            assertThat(result.removals()).hasSize(1);
            assertThat(result.removals().get(0).controllerId()).isEqualTo(player1Id);
            verify(creatureControlService).reconcileControl(gd);
        }

        @Test
        @DisplayName("Aura is put into the graveyard when the host has protection beyond the grant that keeps Auras (CR 702.16n)")
        void auraEvictedByProtectionBesideTheExemptGrant() {
            Permanent aura = auraOnHostWithAuraKeepingGrant(true);

            service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(aura);
        }

        @Test
        @DisplayName("Aura stays attached when the host's only protection is the grant that keeps Auras (CR 702.16n)")
        void auraKeptByExemptGrantAlone() {
            Permanent aura = auraOnHostWithAuraKeepingGrant(false);

            service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).contains(aura);
        }

        private Permanent auraOnHostWithAuraKeepingGrant(boolean protectedOtherwise) {
            Permanent host = createCreature("Bear");
            Card wardCard = createCard("Keeping Ward");
            wardCard.setType(CardType.ENCHANTMENT);
            wardCard.setSubtypes(List.of(CardSubtype.AURA));
            wardCard.addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.BLACK),
                    Subjects.attachedCreature(), ProtectionFromColorsEffect.AuraRemoval.KEEPS_AURAS,
                    ProtectionFromColorsEffect.ColorSet.FIXED));
            Permanent ward = new Permanent(wardCard);
            ward.setAttachedTo(host.getId());
            Permanent aura = createAura("Unholy Strength");
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).addAll(List.of(host, ward, aura));
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, ward)).thenReturn(false);
            when(gameQueryService.hasProtectionFromSource(gd, host, aura)).thenReturn(true);
            when(gameQueryService.hasProtectionFromAuraIgnoringGrantsOf(gd, host, aura, Set.of(ward.getId())))
                    .thenReturn(protectedOtherwise);
            return aura;
        }

        @Test
        @DisplayName("Aura is put into the graveyard when its enchant restriction no longer matches")
        void auraEvictedWhenEnchantRestrictionFails() {
            Permanent host = createCreature("Formerly Animated Land");
            var filter = new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Target must be a creature");
            Permanent aura = createAuraWithEnchantRestriction("Spirit Link", filter);
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, aura)).thenReturn(false);
            when(predicateEvaluationService.checkTargetFilter(eq(filter), eq(host), any()))
                    .thenReturn(Optional.of(GameText.plain("Target must be a creature")));
            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(host);
            assertThat(result.removals()).hasSize(1);
        }

        @Test
        @DisplayName("An illegally attached Aura that is also an Equipment goes to the graveyard (CR 704.5m)")
        void illegallyAttachedAuraThatIsAlsoAnEquipmentGoesToGraveyard() {
            Permanent aura = createAuraThatIsAnEquipment("Holy Strength");
            Permanent host = createAura("Pacifism");
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(aura);
            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasLostAllAbilities(gd, aura)).thenReturn(true);

            service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("An illegally attached Aura controlled by someone else goes to its owner's graveyard")
        void stolenAuraGoesToOwnersGraveyard() {
            Permanent host = createCreature("White Knight");
            Permanent aura = createOwnedAura("Unholy Strength", player2Id);
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, aura)).thenReturn(true);
            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(host);
            assertThat(result.removals()).hasSize(1);
            verify(permanentRemovalService, never()).placeDeparted(
                    eq(gd), any(), eq(player1Id), any(), any(), any(), anyBoolean());
        }

        @Test
        @DisplayName("An illegally attached Aura with an exile-if-it-leaves replacement is exiled to its owner's exile")
        void auraWithExileReplacementIsExiled() {
            Permanent host = createCreature("White Knight");
            Permanent aura = createOwnedAura("Unholy Strength", player2Id);
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(aura);

            MoveOutcome exiled = TestDepartures.outcome(Destination.exile());
            when(permanentRemovalService.moveOutcomes(gd, aura, Destination.graveyard())).thenReturn(List.of(exiled));
            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, aura)).thenReturn(true);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(host);
            assertThat(result.removals()).isEmpty();
            verify(permanentRemovalService).placeDeparted(
                    gd, aura, player2Id, player1Id, Destination.graveyard(), exiled, false);
        }

        @Test
        @DisplayName("Legally attached aura stays put")
        void legalAuraStaysAttached() {
            Permanent host = createCreature("Grizzly Bears");
            var filter = new PermanentPredicateTargetFilter(
                    new PermanentIsCreaturePredicate(), "Target must be a creature");
            Permanent aura = createAuraWithEnchantRestriction("Spirit Link", filter);
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, aura)).thenReturn(false);
            when(predicateEvaluationService.checkTargetFilter(eq(filter), eq(host), any()))
                    .thenReturn(Optional.empty());

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(host, aura);
            assertThat(result.anyChange()).isFalse();
            verify(creatureControlService, never()).reconcileControl(gd);
        }

        @Test
        @DisplayName("Aura whose host already left the battlefield is left to the orphan cleanup")
        void auraOnDepartedHostIgnored() {
            UUID departedHostId = UUID.randomUUID();
            Permanent aura = createAura("Spirit Link");
            aura.setAttachedTo(departedHostId);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.findPermanentById(gd, departedHostId)).thenReturn(null);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(aura);
            assertThat(result.anyChange()).isFalse();
        }

        @Test
        @DisplayName("Aura enchanting a player with protection from its color is put into the graveyard")
        void auraOnProtectedPlayerEvicted() {
            Permanent aura = createAura("Curse of Thirst");
            aura.setAttachedTo(player2Id);
            gd.playerBattlefields.get(player1Id).add(aura);

            when(gameQueryService.getEffectiveColors(gd, aura)).thenReturn(Set.of(CardColor.BLACK));
            when(gameQueryService.playerProtectionFrom(eq(gd), eq(player2Id),
                    argThat(source -> source.colors().contains(CardColor.BLACK)))).thenReturn("black");
            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
            assertThat(result.removals()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("enforceAttachmentLegality - Equipment legality (CR 704.5n)")
    class EquipmentAttachmentLegality {

        @Test
        @DisplayName("Equipment becomes unattached when the equipped permanent stops being a creature")
        void equipmentUnattachesWhenHostNotACreature() {
            Permanent host = createCreature("Formerly Animated Land");
            Permanent equipment = createEquipment("Darksteel Axe");
            equipment.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, host)).thenReturn(false);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(host, equipment);
            assertThat(equipment.getAttachedTo()).isNull();
            assertThat(result.anyChange()).isTrue();
            assertThat(result.removals()).isEmpty();
            verify(creatureControlService).reconcileControl(gd);
        }

        @Test
        @DisplayName("Equipment becomes unattached when the equipped creature has protection from it")
        void equipmentUnattachesWhenHostHasProtection() {
            Permanent host = createCreature("Pro-Artifacts Creature");
            Permanent equipment = createEquipment("Darksteel Axe");
            equipment.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, equipment)).thenReturn(true);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(equipment.getAttachedTo()).isNull();
            assertThat(result.anyChange()).isTrue();
        }

        @Test
        @DisplayName("Equipment becomes unattached when the host stops matching its attach restriction")
        void equipmentUnattachesWhenAttachRestrictionFails() {
            Permanent host = createCreature("No Longer Legendary");
            var restriction = new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY);
            Permanent equipment = createEquipmentWithAttachRestriction("Konda's Banner", restriction);
            equipment.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, host)).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, host, restriction)).thenReturn(false);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(equipment.getAttachedTo()).isNull();
            assertThat(result.anyChange()).isTrue();
        }

        @Test
        @DisplayName("Equipment stays attached while the host still matches its attach restriction")
        void equipmentStaysWhenAttachRestrictionHolds() {
            Permanent host = createCreature("Kamahl, Pit Fighter");
            var restriction = new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY);
            Permanent equipment = createEquipmentWithAttachRestriction("Konda's Banner", restriction);
            equipment.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, host)).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, host, restriction)).thenReturn(true);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(equipment.getAttachedTo()).isEqualTo(host.getId());
            assertThat(result.anyChange()).isFalse();
        }

        @Test
        @DisplayName("Equipment that is a creature while attached becomes unattached, even with reconfigure")
        void creatureEquipmentUnattaches() {
            Permanent host = createCreature("Grizzly Bears");
            Permanent equipment = createEquipment("Acquisition Octopus");
            equipment.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.isCreature(gd, equipment)).thenReturn(true);
            lenient().when(gameQueryService.hasReconfigure(gd, equipment)).thenReturn(true);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(equipment.getAttachedTo()).isNull();
            assertThat(gd.playerBattlefields.get(player1Id)).contains(equipment);
            assertThat(result.anyChange()).isTrue();
        }

        @Test
        @DisplayName("Legally equipped equipment stays attached")
        void legalEquipmentStaysAttached() {
            Permanent host = createCreature("Grizzly Bears");
            Permanent equipment = createEquipment("Darksteel Axe");
            equipment.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(equipment);

            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.hasProtectionFromSource(gd, host, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, equipment)).thenReturn(false);
            when(gameQueryService.isCreature(gd, host)).thenReturn(true);

            var result = service.enforceAttachmentLegality(gd, candidate -> false);

            assertThat(equipment.getAttachedTo()).isEqualTo(host.getId());
            assertThat(result.anyChange()).isFalse();
        }
    }

    // ===== Edge cases =====

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("No auras or equipment on battlefield does not cause errors")
        void noAttachmentsDoesNotCauseErrors() {
            Permanent creature = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(creature);

            service.removeOrphanedAuras(gd, candidate -> false);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(creature);
            verify(permanentRemovalService, never()).placeDeparted(
                    any(), any(), any(), any(), any(), any(), anyBoolean());
        }

        @Test
        @DisplayName("removeOrphanedAuras reconciles the CR 613.1b control state afterwards")
        void removeOrphanedAurasReconcilesControl() {
            service.removeOrphanedAuras(gd, candidate -> false);

            verify(creatureControlService).reconcileControl(gd);
        }
    }

    // ===== Helper methods =====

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

    @Nested
    @DisplayName("enchantableObjects - an Aura that enchants a card in a graveyard")
    class GraveyardEnchantingAura {

        private final com.github.laxika.magicalvibes.model.filter.CardTypePredicate creatureCard =
                new com.github.laxika.magicalvibes.model.filter.CardTypePredicate(CardType.CREATURE);
        private Card aura;

        @BeforeEach
        void setUpAura() {
            aura = createCard("Reanimating Aura");
            aura.setType(CardType.ENCHANTMENT);
            aura.setSubtypes(List.of(CardSubtype.AURA));
            aura.addSpellEffect(com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect.builder()
                    .destination(com.github.laxika.magicalvibes.model.GraveyardChoiceDestination.BATTLEFIELD)
                    .source(com.github.laxika.magicalvibes.model.GraveyardSearchScope.ALL_GRAVEYARDS)
                    .filter(creatureCard)
                    .targetGraveyard(true)
                    .build());
            gd.playerBattlefields.get(player2Id).add(new Permanent(createCard("Bear")));
        }

        @Test
        @DisplayName("Only the matching cards in graveyards can be enchanted, never a creature on the battlefield")
        void offersGraveyardCards() {
            Card match = createCard("Dead Bear");
            Card other = createCard("Spent Spell");
            gd.playerGraveyards.put(player2Id, new ArrayList<>(List.of(match, other)));
            org.mockito.Mockito.lenient().when(predicateEvaluationService.matchesCardPredicate(
                    eq(match), eq(creatureCard), eq(aura.getId()), eq(gd), eq(player2Id))).thenReturn(true);

            var enchantable = service.enchantableObjects(gd, aura, player1Id);

            assertThat(enchantable.graveyardCards()).containsExactly(match);
            assertThat(enchantable.permanentIds()).isEmpty();
            assertThat(service.hasNothingToEnchant(gd, aura, player1Id)).isFalse();
        }

        @Test
        @DisplayName("It has nothing to enchant when no graveyard has a matching card")
        void nothingToEnchant() {
            assertThat(service.hasNothingToEnchant(gd, aura, player1Id)).isTrue();
        }
    }

    private Permanent createAura(String name) {
        Card card = createCard(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        return new Permanent(card);
    }

    private Permanent createAuraThatIsAnEquipment(String name) {
        Card card = createCard(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA, CardSubtype.EQUIPMENT));
        return new Permanent(card);
    }

    private Permanent createOwnedAura(String name, UUID ownerId) {
        Card card = createCard(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        card.setOwnerId(ownerId);
        return new Permanent(card);
    }

    // The enchant restriction must be declared before Permanent creation freezes the card
    private Permanent createAuraWithEnchantRestriction(String name, PermanentPredicateTargetFilter filter) {
        Card card = createCard(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        card.target(filter);
        return new Permanent(card);
    }

    private Permanent createEquipment(String name) {
        Card card = createCard(name);
        card.setType(CardType.ARTIFACT);
        card.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        return new Permanent(card);
    }

    private Permanent createEquipmentWithAttachRestriction(String name, PermanentPredicate restriction) {
        Card card = createCard(name);
        card.setType(CardType.ARTIFACT);
        card.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        card.setAttachRestriction(restriction);
        return new Permanent(card);
    }
}
