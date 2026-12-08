package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ChangeTargetOfTargetSpellToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ChangeTargetOfTargetSpellWithSingleTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChangeTargetOfTargetSpellWithSingleTargetEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @InjectMocks private TargetRedirectionSupport targetRedirectionSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ChangeTargetOfTargetSpellWithSingleTargetEffectHandler changeTargetWithSingleTargetHandler;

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
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));

        // Default: all check methods return valid (empty = no error)
        lenient().when(targetLegalityService.checkSpellTargeting(any(), any(), any(), any(), any(), anyBoolean(), anyInt(), anyBoolean(), anyBoolean()))
                .thenReturn(Optional.empty());
        lenient().when(targetLegalityService.checkGraveyardRetargetCandidate(any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        lenient().when(targetLegalityService.checkSpellTargetOnStack(any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        changeTargetWithSingleTargetHandler = new ChangeTargetOfTargetSpellWithSingleTargetEffectHandler(
                gameQueryService, gameLogService, playerInputService, targetRedirectionSupport,
                new PsychicBattleSupport(targetLegalityService, playerInputService,
                        predicateEvaluationService, gameQueryService));

    }

    // ===== Helper methods =====

        private Card createCard(String name) {
            Card card = new Card();
            card.setName(name);
            return card;
        }

        /** Creates a spell card that targets any permanent or player (e.g. Lightning Bolt). */
        private Card createDamageSpellCard(String name, int damage) {
            Card card = createCard(name);
            card.setType(CardType.INSTANT);
            card.addSpellEffect(DealDamageEffect.toAnyTarget(damage));
            return card;
        }

        private Permanent createCreature(String name) {
            Card card = createCard(name);
            card.setType(CardType.CREATURE);
            return new Permanent(card);
        }

        /** Creates a stack entry representing a spell that targets a single permanent/player. */
        private StackEntry spellEntry(Card card, UUID controllerId, UUID targetId) {
            return new StackEntry(StackEntryType.INSTANT_SPELL, card, controllerId,
                    card.getName(), card.getCastingCostsAndSpellEffects(), 0, targetId, null);
        }

        /** Creates a stack entry for ChangeTargetOfTargetSpellToSourceEffect (e.g. Spellskite trigger). */
        private StackEntry redirectToSourceEntry(Card card, UUID controllerId, UUID targetSpellCardId, UUID sourcePermanentId) {
            return TestStackDoor.triggered(card, controllerId,
                    card.getName(), List.of(new ChangeTargetOfTargetSpellToSourceEffect()),
                    targetSpellCardId, sourcePermanentId);
        }

        /** Creates a stack entry for ChangeTargetOfTargetSpellWithSingleTargetEffect (e.g. Deflection). */
        private StackEntry redirectWithSingleTargetEntry(Card card, UUID controllerId, UUID targetSpellCardId) {
            return new StackEntry(StackEntryType.INSTANT_SPELL, card, controllerId,
                    card.getName(), List.of(new ChangeTargetOfTargetSpellWithSingleTargetEffect()),
                    0, targetSpellCardId, null);
        }

        private StackEntry redirectWithSingleTargetEntry(Card card, UUID controllerId, UUID targetSpellCardId,
                                                         UUID sourcePermanentId) {
            return new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId,
                    card.getName(), List.of(ChangeTargetOfTargetSpellWithSingleTargetEffect.sourceCreatureTargetsOnly()),
                    targetSpellCardId, sourcePermanentId);
        }

        /** Adds a stack entry and stubs gameQueryService to find it by card ID. */
        private void addToStack(StackEntry stackEntry) {
            gd.stack.add(stackEntry);
            lenient().when(gameQueryService.findStackEntryByCardId(gd, stackEntry.getCard().getId()))
                    .thenReturn(stackEntry);
        }

        private String captureLogMessage() {
            ArgumentCaptor<GameLogEntry> captor = ArgumentCaptor.forClass(GameLogEntry.class);
            verify(gameLogService).append(eq(gd), captor.capture());
            return captor.getValue().plainText();
        }

        // =========================================================================
        // ChangeTargetOfTargetSpellWithSingleTargetEffect
        // =========================================================================

    @Test
            @DisplayName("Does nothing when target spell is no longer on the stack")
            void doesNothingWhenTargetSpellNotOnStack() {
                Card redirectCard = createCard("Deflection");
                UUID missingCardId = UUID.randomUUID();
                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, missingCardId);

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(GameText.class));
                verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
            }

            @Test
            @DisplayName("Logs when target spell has multiple targets (not a single-target spell)")
            void logsWhenSpellHasMultipleTargets() {
                Card redirectCard = createCard("Deflection");
                Card targetSpellCard = createCard("Arc Trail");
                StackEntry targetSpell = new StackEntry(StackEntryType.INSTANT_SPELL, targetSpellCard,
                        player2Id, "Arc Trail", List.of(), 0, List.of(UUID.randomUUID(), UUID.randomUUID()));
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                assertThat(captureLogMessage()).contains("no longer has a single target");
                verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(GameText.class));
            }

            @Test
            @DisplayName("Logs when target spell has no target at all")
            void logsWhenSpellHasNoTarget() {
                Card redirectCard = createCard("Deflection");
                Card targetSpellCard = createCard("Wrath of God");
                StackEntry targetSpell = new StackEntry(StackEntryType.SORCERY_SPELL, targetSpellCard,
                        player2Id, "Wrath of God", List.of(), 0);
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                assertThat(captureLogMessage()).contains("no longer has a single target");
                verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(GameText.class));
            }

            @Test
            @DisplayName("Logs when no legal new targets are available")
            void logsWhenNoLegalNewTargets() {
                Card redirectCard = createCard("Deflection");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent target = createCreature("Grizzly Bears");
                gd.playerBattlefields.get(player2Id).add(target);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, target.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                // All candidates fail validation
                when(targetLegalityService.checkSpellTargeting(any(), any(), any(), isNull(), any(), anyBoolean(), anyInt(), anyBoolean(), anyBoolean()))
                        .thenReturn(Optional.of(GameText.plain("illegal target")));

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                assertThat(captureLogMessage()).contains("No legal new target");
                verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(GameText.class));
            }

            @Test
            @DisplayName("Begins permanent choice with valid new targets")
            void beginsPermanentChoiceWithValidTargets() {
                Card redirectCard = createCard("Deflection");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent currentTarget = createCreature("Grizzly Bears");
                Permanent newTarget = createCreature("Serra Angel");
                gd.playerBattlefields.get(player2Id).add(currentTarget);
                gd.playerBattlefields.get(player1Id).add(newTarget);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, currentTarget.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                // player IDs fail validation (not legal targets for this spell)
                lenient().when(targetLegalityService.checkSpellTargeting(eq(gd), eq(targetSpellCard), eq(player1Id), isNull(), eq(player2Id), anyBoolean(), anyInt(), anyBoolean(), anyBoolean()))
                        .thenReturn(Optional.of(GameText.plain("illegal")));
                lenient().when(targetLegalityService.checkSpellTargeting(eq(gd), eq(targetSpellCard), eq(player2Id), isNull(), eq(player2Id), anyBoolean(), anyInt(), anyBoolean(), anyBoolean()))
                        .thenReturn(Optional.of(GameText.plain("illegal")));

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                assertThat(gd.interaction.permanentChoiceContext())
                        .isInstanceOf(PermanentChoiceContext.SpellRetarget.class);

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id),
                        idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue())
                        .contains(newTarget.getId())
                        .doesNotContain(currentTarget.getId());
            }

            @Test
            @DisplayName("Excludes the current target from valid new targets")
            void excludesCurrentTarget() {
                Card redirectCard = createCard("Deflection");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent onlyTarget = createCreature("Grizzly Bears");
                gd.playerBattlefields.get(player2Id).add(onlyTarget);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, onlyTarget.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                // Player IDs also fail validation
                when(targetLegalityService.checkSpellTargeting(eq(gd), eq(targetSpellCard), eq(player1Id), isNull(), eq(player2Id), anyBoolean(), anyInt(), anyBoolean(), anyBoolean()))
                        .thenReturn(Optional.of(GameText.plain("illegal")));
                when(targetLegalityService.checkSpellTargeting(eq(gd), eq(targetSpellCard), eq(player2Id), isNull(), eq(player2Id), anyBoolean(), anyInt(), anyBoolean(), anyBoolean()))
                        .thenReturn(Optional.of(GameText.plain("illegal")));

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                assertThat(captureLogMessage()).contains("No legal new target");
            }

            @Test
            @DisplayName("Players are included as valid new targets when legal")
            void playersIncludedAsValidTargets() {
                Card redirectCard = createCard("Deflection");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent currentTarget = createCreature("Grizzly Bears");
                gd.playerBattlefields.get(player2Id).add(currentTarget);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, currentTarget.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                // player2Id fails, player1Id passes (default: Optional.empty() = legal)
                lenient().when(targetLegalityService.checkSpellTargeting(eq(gd), eq(targetSpellCard), eq(player2Id), isNull(), eq(player2Id), anyBoolean(), anyInt(), anyBoolean(), anyBoolean()))
                        .thenReturn(Optional.of(GameText.plain("illegal")));

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id),
                        idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue()).contains(player1Id);
            }

            @Test
            @DisplayName("playerTargetsOnly offers players and never permanents")
            void playerOnlyOffersPlayers() {
                Card redirectCard = createCard("Reflecting Mirror");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent permanentCandidate = createCreature("Grizzly Bears");
                gd.playerBattlefields.get(player1Id).add(permanentCandidate);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, player2Id);
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                changeTargetWithSingleTargetHandler.resolve(
                        gd, entry, ChangeTargetOfTargetSpellWithSingleTargetEffect.playersOnly());

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id), idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue())
                        .containsExactly(player1Id)
                        .doesNotContain(permanentCandidate.getId(), player2Id);
            }

            @Test
            @DisplayName("creatureTargetsOnly: logs when the target spell's single target isn't a creature")
            void creatureOnlyLogsWhenTargetIsNotACreature() {
                Card redirectCard = createCard("Meddle");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent currentTarget = createCreature("Grizzly Bears");
                gd.playerBattlefields.get(player2Id).add(currentTarget);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, player1Id);
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect(true));

                assertThat(captureLogMessage()).contains("doesn't target a creature");
                verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(GameText.class));
            }

            @Test
            @DisplayName("creatureTargetsOnly: offers only other creatures, never players")
            void creatureOnlyOffersCreaturesOnly() {
                Card redirectCard = createCard("Meddle");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent currentTarget = createCreature("Grizzly Bears");
                Permanent otherCreature = createCreature("Serra Angel");
                gd.playerBattlefields.get(player2Id).add(currentTarget);
                gd.playerBattlefields.get(player1Id).add(otherCreature);

                when(gameQueryService.findPermanentById(gd, currentTarget.getId())).thenReturn(currentTarget);
                when(gameQueryService.findPermanentById(gd, otherCreature.getId())).thenReturn(otherCreature);
                when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, currentTarget.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, targetSpellCard.getId());

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect(true));

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id), idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue()).containsExactly(otherCreature.getId());
            }

            @Test
            @DisplayName("sourceCreatureTargetsOnly: redirects a spell targeting its source creature")
            void sourceCreatureOnlyOffersOtherCreatures() {
                Card redirectCard = createCard("Quicksilver Dragon");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent sourceCreature = createCreature("Quicksilver Dragon");
                Permanent otherCreature = createCreature("Serra Angel");
                gd.playerBattlefields.get(player1Id).add(sourceCreature);
                gd.playerBattlefields.get(player2Id).add(otherCreature);

                when(gameQueryService.findPermanentById(gd, sourceCreature.getId())).thenReturn(sourceCreature);
                when(gameQueryService.findPermanentById(gd, otherCreature.getId())).thenReturn(otherCreature);
                when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, sourceCreature.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(
                        redirectCard, player1Id, targetSpellCard.getId(), sourceCreature.getId());

                changeTargetWithSingleTargetHandler.resolve(
                        gd, entry, ChangeTargetOfTargetSpellWithSingleTargetEffect.sourceCreatureTargetsOnly());

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id), idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue()).containsExactly(otherCreature.getId());
            }

            @Test
            @DisplayName("sourceCreatureTargetsOnly: does nothing when the spell targets another creature")
            void sourceCreatureOnlyDoesNothingForAnotherCreature() {
                Card redirectCard = createCard("Quicksilver Dragon");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                UUID sourceCreatureId = UUID.randomUUID();
                Permanent otherCreature = createCreature("Serra Angel");
                gd.playerBattlefields.get(player2Id).add(otherCreature);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, otherCreature.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectWithSingleTargetEntry(
                        redirectCard, player1Id, targetSpellCard.getId(), sourceCreatureId);

                changeTargetWithSingleTargetHandler.resolve(
                        gd, entry, ChangeTargetOfTargetSpellWithSingleTargetEffect.sourceCreatureTargetsOnly());

                assertThat(captureLogMessage()).contains("doesn't target this creature");
                verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(GameText.class));
            }

            @Test
            @DisplayName("Excludes invalid candidates on the stack via checkSpellTargetOnStack")
            void excludesInvalidStackCandidates() {
                Card redirectCard = createCard("Deflection");
                Card counterspellCard = createCard("Counterspell");
                counterspellCard.setType(CardType.INSTANT);
                counterspellCard.addSpellEffect(new CounterSpellEffect());

                Card currentTargetSpell = createCard("Giant Growth");
                Card validSpell = createCard("Shock");
                Card invalidSpell = createCard("Lightning Bolt");

                StackEntry currentTargetEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        currentTargetSpell, player2Id, "Giant Growth", List.of(), 0);
                StackEntry validEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        validSpell, player2Id, "Shock", List.of(), 0);
                StackEntry invalidEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        invalidSpell, player1Id, "Lightning Bolt", List.of(), 0);

                // Counterspell targets Giant Growth on the stack
                StackEntry counterspellEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        counterspellCard, player2Id, "Counterspell", counterspellCard.getCastingCostsAndSpellEffects(),
                        currentTargetSpell.getId(), Zone.STACK);
                addToStack(currentTargetEntry);
                addToStack(validEntry);
                addToStack(invalidEntry);
                addToStack(counterspellEntry);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, counterspellCard.getId());

                // Lightning Bolt fails spell-target validation
                when(targetLegalityService.checkSpellTargetOnStack(eq(gd), eq(invalidSpell.getId()), any(), eq(player2Id)))
                        .thenReturn(Optional.of("not a valid spell target"));

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id),
                        idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue())
                        .contains(validSpell.getId())
                        .doesNotContain(invalidSpell.getId())
                        .doesNotContain(currentTargetSpell.getId());
            }

            @Test
            @DisplayName("Collects targets from the stack when target zone is STACK")
            void collectsTargetsFromStackWhenZoneIsStack() {
                Card redirectCard = createCard("Deflection");
                Card counterspellCard = createCard("Counterspell");
                counterspellCard.setType(CardType.INSTANT);
                counterspellCard.addSpellEffect(new CounterSpellEffect());

                Card targetOnStack = createCard("Giant Growth");
                Card anotherSpellOnStack = createCard("Lightning Bolt");

                StackEntry giantGrowthEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        targetOnStack, player2Id, "Giant Growth", List.of(), 0);
                StackEntry anotherEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        anotherSpellOnStack, player2Id, "Lightning Bolt", List.of(), 0);

                // Counterspell targets Giant Growth on the stack
                StackEntry counterspellEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        counterspellCard, player2Id, "Counterspell", counterspellCard.getCastingCostsAndSpellEffects(),
                        targetOnStack.getId(), Zone.STACK);
                addToStack(giantGrowthEntry);
                addToStack(anotherEntry);
                addToStack(counterspellEntry);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, counterspellCard.getId());

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id),
                        idsCaptor.capture(), any(GameText.class));

                // Counterspell should NOT be a candidate for its own retargeting
                assertThat(idsCaptor.getValue())
                        .doesNotContain(counterspellCard.getId());
            }

            @Test
            @DisplayName("Collects targets from graveyards when target zone is GRAVEYARD")
            void collectsTargetsFromGraveyardWhenZoneIsGraveyard() {
                Card redirectCard = createCard("Deflection");
                Card graveyardSpellCard = createCard("Raise Dead");
                graveyardSpellCard.setType(CardType.SORCERY);
                ReturnCardFromGraveyardEffect graveyardEffect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                        .targetGraveyard(true)
                        .build();
                graveyardSpellCard.addSpellEffect(graveyardEffect);

                Card currentGraveyardTarget = createCard("Grizzly Bears");
                currentGraveyardTarget.setType(CardType.CREATURE);
                Card anotherGraveyardCard = createCard("Serra Angel");
                anotherGraveyardCard.setType(CardType.CREATURE);
                gd.playerGraveyards.get(player1Id).add(currentGraveyardTarget);
                gd.playerGraveyards.get(player2Id).add(anotherGraveyardCard);

                StackEntry graveyardSpell = new StackEntry(StackEntryType.INSTANT_SPELL,
                        graveyardSpellCard, player2Id, "Raise Dead", graveyardSpellCard.getCastingCostsAndSpellEffects(),
                        currentGraveyardTarget.getId(), Zone.GRAVEYARD);
                addToStack(graveyardSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, graveyardSpellCard.getId());

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id),
                        idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue())
                        .contains(anotherGraveyardCard.getId())
                        .doesNotContain(currentGraveyardTarget.getId());
            }

            @Test
            @DisplayName("Filters graveyard targets by controller's graveyard scope")
            void filtersGraveyardTargetsByControllerScope() {
                Card redirectCard = createCard("Deflection");
                Card graveyardSpellCard = createCard("Disentomb");
                graveyardSpellCard.setType(CardType.SORCERY);
                ReturnCardFromGraveyardEffect graveyardEffect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .source(GraveyardSearchScope.CONTROLLERS_GRAVEYARD)
                        .targetGraveyard(true)
                        .build();
                graveyardSpellCard.addSpellEffect(graveyardEffect);

                Card cardInControllerGraveyard = createCard("Grizzly Bears");
                cardInControllerGraveyard.setType(CardType.CREATURE);
                Card cardInOpponentGraveyard = createCard("Serra Angel");
                cardInOpponentGraveyard.setType(CardType.CREATURE);
                Card currentTarget = createCard("Elvish Mystic");
                currentTarget.setType(CardType.CREATURE);

                // Controller is player2 A?€�t only player2's graveyard should be valid
                gd.playerGraveyards.get(player2Id).add(cardInControllerGraveyard);
                gd.playerGraveyards.get(player2Id).add(currentTarget);
                gd.playerGraveyards.get(player1Id).add(cardInOpponentGraveyard);

                StackEntry graveyardSpell = new StackEntry(StackEntryType.INSTANT_SPELL,
                        graveyardSpellCard, player2Id, "Disentomb", graveyardSpellCard.getCastingCostsAndSpellEffects(),
                        currentTarget.getId(), Zone.GRAVEYARD);
                addToStack(graveyardSpell);

                StackEntry entry = redirectWithSingleTargetEntry(redirectCard, player1Id, graveyardSpellCard.getId());

                // Opponent's graveyard card fails validation (controller scope)
                when(targetLegalityService.checkGraveyardRetargetCandidate(
                                eq(gd), eq(graveyardSpellCard), eq(cardInOpponentGraveyard.getId()), eq(player2Id)))
                        .thenReturn(Optional.of(GameText.plain("not in controller's graveyard")));

                changeTargetWithSingleTargetHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellWithSingleTargetEffect());

                @SuppressWarnings("unchecked")
                ArgumentCaptor<List<UUID>> idsCaptor = ArgumentCaptor.forClass(List.class);
                verify(playerInputService).beginPermanentChoice(eq(gd), eq(player1Id),
                        idsCaptor.capture(), any(GameText.class));

                assertThat(idsCaptor.getValue())
                        .contains(cardInControllerGraveyard.getId())
                        .doesNotContain(cardInOpponentGraveyard.getId())
                        .doesNotContain(currentTarget.getId());
            }
}
