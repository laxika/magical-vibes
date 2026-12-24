package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestDepartures;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.DestroyAttachmentsOnTargetCreatureEffect;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DestroyAttachmentsOnTargetCreatureEffectHandlerTest {

    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private GraveyardService graveyardService;
    @Mock private DamagePreventionService damagePreventionService;
    @Mock private GameOutcomeService gameOutcomeService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private LifeSupport lifeSupport;
    @InjectMocks private DestructionSupport destructionSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private DestroyAttachmentsOnTargetCreatureEffectHandler handler;

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.hasEffectiveSubtype(any(), any(), any()))
                .thenAnswer(invocation -> invocation.<Permanent>getArgument(1).getCard().getSubtypes()
                        .contains(invocation.<CardSubtype>getArgument(2)));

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
        handler = new DestroyAttachmentsOnTargetCreatureEffectHandler(destructionSupport, gameQueryService);

        lenient().when(permanentRemovalService.canDepart(any(), any(), any())).thenReturn(true);
        lenient().when(permanentRemovalService.depart(any(), any(), any(), any())).thenReturn(Zone.GRAVEYARD);
        TestDepartures.withoutReplacements(permanentRemovalService);
        org.springframework.test.util.ReflectionTestUtils.setField(destructionSupport, "departureService",
                new DepartureService(gameQueryService, permanentRemovalService, graveyardService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport.class), gameLogService));
    }

    // ===== Helper methods =====

        private Card createCard(String name) {
            Card card = new Card();
            card.setName(name);
            return card;
        }

        private Card createCreatureCard(String name) {
            Card card = createCard(name);
            card.setType(CardType.CREATURE);
            card.setPower(2);
            card.setToughness(2);
            return card;
        }

        private Card createArtifactCard(String name, String manaCost) {
            Card card = createCard(name);
            card.setType(CardType.ARTIFACT);
            card.setManaCost(manaCost);
            return card;
        }

        private Card createAuraCard(String name) {
            Card card = createCard(name);
            card.setType(CardType.ENCHANTMENT);
            card.setSubtypes(List.of(CardSubtype.AURA));
            return card;
        }

        private Permanent addPermanent(UUID playerId, Card card) {
            Permanent permanent = new Permanent(card);
            gd.playerBattlefields.get(playerId).add(permanent);
            return permanent;
        }

        private Permanent addCreature(UUID playerId, String name) {
            return addPermanent(playerId, createCreatureCard(name));
        }

        private StackEntry sorceryEntry(Card card, UUID controllerId, UUID targetId) {
            return new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId,
                    card.getName(), List.of(), 0, targetId, null);
        }

        @Test
        @DisplayName("Destroys equipment attached to target creature")
        void destroysAttachedEquipment() {
            Permanent angel = addCreature(player2Id, "Serra Angel");

            Card scimitarCard = createArtifactCard("Leonin Scimitar", "{1}");
            scimitarCard.setSubtypes(List.of(CardSubtype.EQUIPMENT));
            Permanent scimitar = addPermanent(player2Id, scimitarCard);
            scimitar.setAttachedTo(angel.getId());

            Card card = createCard("Turn to Slag");
            StackEntry entry = sorceryEntry(card, player1Id, angel.getId());

            handler.resolve(gd, entry, new DestroyAttachmentsOnTargetCreatureEffect(false, true));

            verify(permanentRemovalService).depart(eq(gd), eq(scimitar), eq(DepartureIntent.destroy(scimitar.getId(), false)), any());
            verify(gameLogService).append(gd, GameLog.isDestroyed(scimitar.getCard()));
        }

        @Test
        @DisplayName("Destroys an attached artifact that is an Equipment only through an effect")
        void destroysAttachedEquipmentByEffect() {
            Permanent angel = addCreature(player2Id, "Serra Angel");
            Permanent relic = addPermanent(player2Id, createArtifactCard("Darksteel Relic", "{0}"));
            relic.setAttachedTo(angel.getId());
            lenient().when(gameQueryService.hasEffectiveSubtype(gd, relic, CardSubtype.EQUIPMENT)).thenReturn(true);

            StackEntry entry = sorceryEntry(createCard("Turn to Slag"), player1Id, angel.getId());

            handler.resolve(gd, entry, new DestroyAttachmentsOnTargetCreatureEffect(false, true));

            verify(permanentRemovalService).depart(eq(gd), eq(relic), eq(DepartureIntent.destroy(relic.getId(), false)), any());
        }

        @Test
        @DisplayName("Destroys both Auras and Equipment attached to target creature")
        void destroysAurasAndEquipment() {
            Permanent angel = addCreature(player2Id, "Serra Angel");

            Card scimitarCard = createArtifactCard("Leonin Scimitar", "{1}");
            scimitarCard.setSubtypes(List.of(CardSubtype.EQUIPMENT));
            Permanent scimitar = addPermanent(player2Id, scimitarCard);
            scimitar.setAttachedTo(angel.getId());

            Permanent pacifism = addPermanent(player1Id, createAuraCard("Pacifism"));
            pacifism.setAttachedTo(angel.getId());

            Card card = createCard("Strip Bare");
            StackEntry entry = sorceryEntry(card, player1Id, angel.getId());

            handler.resolve(gd, entry, new DestroyAttachmentsOnTargetCreatureEffect(true, true));

            verify(permanentRemovalService).depart(eq(gd), eq(scimitar), eq(DepartureIntent.destroy(scimitar.getId(), false)), any());
            verify(permanentRemovalService).depart(eq(gd), eq(pacifism), eq(DepartureIntent.destroy(pacifism.getId(), false)), any());
        }

        @Test
        @DisplayName("Equipment-only mode leaves attached Auras alone")
        void equipmentOnlyLeavesAuras() {
            Permanent angel = addCreature(player2Id, "Serra Angel");

            Permanent pacifism = addPermanent(player1Id, createAuraCard("Pacifism"));
            pacifism.setAttachedTo(angel.getId());

            Card card = createCard("Turn to Slag");
            StackEntry entry = sorceryEntry(card, player1Id, angel.getId());

            handler.resolve(gd, entry, new DestroyAttachmentsOnTargetCreatureEffect(false, true));

            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Once \"that creature\" has left, destroys the Equipment the entry recorded as attached to it")
        void destroysRecordedEquipmentOfDepartedCreature() {
            UUID departedCreatureId = UUID.randomUUID();
            Card scimitarCard = createArtifactCard("Leonin Scimitar", "{1}");
            scimitarCard.setSubtypes(List.of(CardSubtype.EQUIPMENT));
            Permanent scimitar = addPermanent(player2Id, scimitarCard);
            Card otherCard = createArtifactCard("Bonesplitter", "{1}");
            otherCard.setSubtypes(List.of(CardSubtype.EQUIPMENT));
            addPermanent(player2Id, otherCard);

            StackEntry entry = TestStackDoor.triggered(createCard("Corrosive Ooze"),
                    player1Id, "Corrosive Ooze's end-of-combat ability", List.of(), departedCreatureId, (UUID) null);
            entry.setNonTargeting(true);
            entry.rememberLastKnownPermanentAttachments(departedCreatureId,
                    new com.github.laxika.magicalvibes.model.rules.DepartedAttachments(List.of(),
                            List.of(scimitar.getId())));

            handler.resolve(gd, entry, new DestroyAttachmentsOnTargetCreatureEffect(false, true));

            verify(permanentRemovalService).depart(eq(gd), eq(scimitar),
                    eq(DepartureIntent.destroy(scimitar.getId(), false)), any());
            verify(permanentRemovalService, org.mockito.Mockito.times(1)).depart(any(), any(), any(), any());
        }

        @Test
        @DisplayName("No attachments to destroy resolves without error")
        void noAttachmentsResolvesCleanly() {
            Permanent angel = addCreature(player2Id, "Serra Angel");

            Card card = createCard("Strip Bare");
            StackEntry entry = sorceryEntry(card, player1Id, angel.getId());

            handler.resolve(gd, entry, new DestroyAttachmentsOnTargetCreatureEffect(true, true));

            verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
        }
}
