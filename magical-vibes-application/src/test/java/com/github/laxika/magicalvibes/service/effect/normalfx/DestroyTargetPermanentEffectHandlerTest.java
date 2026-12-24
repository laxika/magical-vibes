package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.testutil.TestDepartures;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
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
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.ObjectProvider;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DestroyTargetPermanentEffectHandlerTest {

    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private GraveyardService graveyardService;
    @Mock private DamagePreventionService damagePreventionService;
    @Mock private GameOutcomeService gameOutcomeService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private LifeSupport lifeSupport;
    @Mock private ObjectProvider<PermanentControlSupport> permanentControlSupportProvider;
    @Mock private PermanentControlSupport permanentControlSupport;
    @InjectMocks private DestructionSupport destructionSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private DestroyTargetPermanentEffectHandler destroyTargetPermanentHandler;

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());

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
        destroyTargetPermanentHandler = new DestroyTargetPermanentEffectHandler(destructionSupport, gameQueryService,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.class),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.AmountEvaluationService.class));

        lenient().when(permanentRemovalService.canDepart(any(), any(), any())).thenReturn(true);
        lenient().when(permanentRemovalService.depart(any(), any(), any(), any())).thenReturn(Zone.GRAVEYARD);
        lenient().when(permanentControlSupportProvider.getObject()).thenReturn(permanentControlSupport);
        TestDepartures.withoutReplacements(permanentRemovalService);
        org.springframework.test.util.ReflectionTestUtils.setField(destructionSupport, "departureService",
                new DepartureService(gameQueryService, permanentRemovalService, graveyardService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport.class), gameLogService));
    }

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

        private Card createLandCard(String name) {
            Card card = createCard(name);
            card.setType(CardType.LAND);
            return card;
        }

        private Card createArtifactCard(String name, String manaCost) {
            Card card = createCard(name);
            card.setType(CardType.ARTIFACT);
            card.setManaCost(manaCost);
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

        private StackEntry instantEntry(Card card, UUID controllerId, UUID targetId) {
            return new StackEntry(StackEntryType.INSTANT_SPELL, card, controllerId,
                    card.getName(), List.of(), 0, targetId, null);
        }

        private StackEntry triggeredAbilityEntry(Card card, UUID controllerId, UUID targetId, UUID sourcePermanentId) {
            return TestStackDoor.triggered(card, controllerId,
                    card.getName(), List.of(), targetId, sourcePermanentId);
        }

        private StackEntry activatedAbilityEntry(Card card, UUID controllerId, UUID targetId, UUID sourcePermanentId) {
            return new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId,
                    card.getName(), List.of(), targetId, sourcePermanentId);
        }

    @Test
            @DisplayName("Destroys target creature")
            void destroysTargetCreature() {
                Permanent bears = addCreature(player2Id, "Grizzly Bears");

                Card terrorCard = createCard("Terror");
                StackEntry entry = instantEntry(terrorCard, player1Id, bears.getId());
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect();

                when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);
                when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player2Id);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService).depart(eq(gd), eq(bears), eq(DepartureIntent.destroy(bears.getId(), false)), any());
                org.assertj.core.api.Assertions.assertThat(entry.getRemovedPermanentControllers())
                        .containsEntry(bears.getId(), player2Id);
                verify(gameLogService).append(gd, GameLog.isDestroyed(bears.getCard()));
            }

            @Test
            @DisplayName("Destroys target artifact")
            void destroysTargetArtifact() {
                Card spellbookCard = createArtifactCard("Spellbook", "{0}");
                Permanent spellbook = addPermanent(player2Id, spellbookCard);

                Card shatterCard = createCard("Shatter");
                StackEntry entry = instantEntry(shatterCard, player1Id, spellbook.getId());
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect();

                when(gameQueryService.findPermanentById(gd, spellbook.getId())).thenReturn(spellbook);
                when(gameQueryService.findPermanentController(gd, spellbook.getId())).thenReturn(player2Id);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService).depart(eq(gd), eq(spellbook), eq(DepartureIntent.destroy(spellbook.getId(), false)), any());
                verify(gameLogService).append(gd, GameLog.isDestroyed(spellbook.getCard()));
            }

            @Test
            @DisplayName("Does nothing when target is not found (fizzle)")
            void fizzlesWhenTargetRemoved() {
                UUID removedId = UUID.randomUUID();

                Card terrorCard = createCard("Terror");
                StackEntry entry = instantEntry(terrorCard, player1Id, removedId);
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect();

                when(gameQueryService.findPermanentById(gd, removedId)).thenReturn(null);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
            }

            @Test
            @DisplayName("Indestructible creature survives targeted destruction")
            void indestructibleSurvivesTargetedDestruction() {
                Permanent golem = addCreature(player2Id, "Indestructible Golem");

                Card terrorCard = createCard("Terror");
                StackEntry entry = instantEntry(terrorCard, player1Id, golem.getId());
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect();

                when(gameQueryService.findPermanentById(gd, golem.getId())).thenReturn(golem);
                when(gameQueryService.findPermanentController(gd, golem.getId())).thenReturn(player2Id);
                when(gameQueryService.hasKeyword(gd, golem, Keyword.INDESTRUCTIBLE)).thenReturn(true);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService, never()).depart(any(), any(), any(), any());
                verify(gameLogService, never()).append(eq(gd), eq(GameLog.isDestroyed(golem.getCard())));
            }

            @Test
            @DisplayName("Records the target's departure, one that stayed included, for \"if it dies this way\" readers")
            void recordsTheTargetsDeparture() {
                Permanent golem = addCreature(player2Id, "Indestructible Golem");

                Card terrorCard = createCard("Terror");
                StackEntry entry = instantEntry(terrorCard, player1Id, golem.getId());

                when(gameQueryService.findPermanentById(gd, golem.getId())).thenReturn(golem);
                when(gameQueryService.findPermanentController(gd, golem.getId())).thenReturn(player2Id);
                when(gameQueryService.hasKeyword(gd, golem, Keyword.INDESTRUCTIBLE)).thenReturn(true);

                destroyTargetPermanentHandler.resolve(gd, entry, new DestroyTargetPermanentEffect());

                assertThat(entry.getResolutionResults()
                                .departures(StepKind.DESTROY))
                        .singleElement()
                        .satisfies(result -> {
                            assertThat(result.permanentId()).isEqualTo(golem.getId());
                            assertThat(result.destroyed()).isFalse();
                        });
                assertThat(entry.getResolutionResults()
                        .outcome(StepKind.DESTROY).happened()).isFalse();
            }

            @Test
            @DisplayName("Records the Equipment attached to the target as it was destroyed in its departure")
            void recordsTheEquipmentAttachedToTheDestroyedTarget() {
                Permanent bears = addCreature(player2Id, "Grizzly Bears");
                Card equipmentCard = createArtifactCard("Bonesplitter", "{1}");
                equipmentCard.setSubtypes(List.of(CardSubtype.EQUIPMENT));
                Permanent equipment = addPermanent(player1Id, equipmentCard);
                equipment.setAttachedTo(bears.getId());
                Permanent unattached = addPermanent(player1Id, createArtifactCard("Spellbook", "{0}"));

                StackEntry entry = instantEntry(createCard("Terror"), player1Id, bears.getId());

                when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);
                when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player2Id);
                when(gameQueryService.hasEffectiveSubtype(gd, equipment, CardSubtype.EQUIPMENT)).thenReturn(true);
                when(permanentRemovalService.depart(eq(gd), eq(bears), any(), any()))
                        .thenAnswer(invocation -> {
                            gd.playerBattlefields.get(player2Id).remove(bears);
                            return Zone.GRAVEYARD;
                        });

                destroyTargetPermanentHandler.resolve(gd, entry, new DestroyTargetPermanentEffect());

                assertThat(entry.getResolutionResults().departureOf(bears.getId()))
                        .hasValueSatisfying(result -> {
                            assertThat(result.left()).isTrue();
                            assertThat(result.lastKnownAttachments().equipmentPermanentIds())
                                    .containsExactly(equipment.getId())
                                    .doesNotContain(unattached.getId());
                        });
            }

            @Test
            @DisplayName("Destruction is logged")
            void destructionIsLogged() {
                Permanent bears = addCreature(player2Id, "Grizzly Bears");

                Card terrorCard = createCard("Terror");
                StackEntry entry = instantEntry(terrorCard, player1Id, bears.getId());
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect();

                when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);
                when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player2Id);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(gameLogService).append(gd, GameLog.isDestroyed(bears.getCard()));
            }

            @Test
            @DisplayName("Creates token for target's controller when tokenForController is set")
            void createsTokenForControllerWhenSpecified() {
                Permanent bears = addCreature(player2Id, "Grizzly Bears");

                Card beastWithinCard = createCard("Beast Within");
                StackEntry entry = instantEntry(beastWithinCard, player1Id, bears.getId());
                CreateTokenEffect token = new CreateTokenEffect(
                        "Beast", 3, 3, CardColor.GREEN, List.of(CardSubtype.BEAST),
                        Set.of(), Set.of());
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect(false, token);

                when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);
                when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player2Id);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService).depart(eq(gd), eq(bears), eq(DepartureIntent.destroy(bears.getId(), false)), any());
                verify(permanentControlSupport).applyCreateToken(eq(gd), eq(player2Id), eq(token), eq(1), any());
            }

            @Test
            @DisplayName("Preserves tapped state when creating a tapped token for the target's controller")
            void preservesTappedTokenState() {
                Permanent bears = addCreature(player2Id, "Grizzly Bears");

                Card cityscapeLevelerCard = createCard("Cityscape Leveler");
                StackEntry entry = instantEntry(cityscapeLevelerCard, player1Id, bears.getId());
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect(false,
                        CreateTokenEffect.ofPowerstoneToken(new Fixed(1)));

                when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);
                when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player2Id);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(permanentControlSupport).applyCreateToken(
                        eq(gd), eq(player2Id), argThat(CreateTokenEffect::tapped), eq(1), any());
            }

            @Test
            @DisplayName("Creates the conditional token only when the source controller controlled the target")
            void createsConditionalTokenOnlyForSourceController() {
                Permanent bears = addCreature(player1Id, "Grizzly Bears");

                Card demolitionCard = createCard("Gleeful Demolition");
                StackEntry entry = sorceryEntry(demolitionCard, player1Id, bears.getId());
                CreateTokenEffect token = new CreateTokenEffect(
                        "Phyrexian Goblin", 1, 1, CardColor.RED,
                        List.of(CardSubtype.PHYREXIAN, CardSubtype.GOBLIN), Set.of(), Set.of());
                DestroyTargetPermanentEffect effect = new DestroyTargetPermanentEffect(false, token, true);

                when(gameQueryService.findPermanentById(gd, bears.getId())).thenReturn(bears);
                when(gameQueryService.findPermanentController(gd, bears.getId())).thenReturn(player2Id);

                destroyTargetPermanentHandler.resolve(gd, entry, effect);

                verify(permanentRemovalService).depart(eq(gd), eq(bears), eq(DepartureIntent.destroy(bears.getId(), false)), any());
                verify(permanentControlSupport, never()).applyCreateToken(any(), any(), any(), anyInt(), any());
            }
}
