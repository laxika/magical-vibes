package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.service.target.MultiSpellTargetLegality;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ChangeTargetOfTargetSpellToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ChangeTargetOfTargetSpellWithSingleTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChangeTargetOfTargetSpellToSourceEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private TargetTriggers targetTriggers;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @InjectMocks private PsychicBattleSupport psychicBattleSupport;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private ChangeTargetOfTargetSpellToSourceEffectHandler changeTargetToSourceHandler;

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

        // Default: every candidate is a legal new target
        lenient().when(targetLegalityService.isLegalNewTarget(any(), any(), anyInt(), any())).thenReturn(true);
        lenient().when(targetLegalityService.newTargetLegality(any(), any())).thenAnswer(call -> {
            GameData gameData = call.getArgument(0);
            StackEntry judged = call.getArgument(1);
            return new MultiSpellTargetLegality((position, target) ->
                    targetLegalityService.isLegalNewTarget(gameData, judged, position, target),
                    targets -> true, new int[judged.targetSlots().size()]);
        });
        lenient().when(gameQueryService.withQueryScope(any(), any())).thenAnswer(
                call -> ((java.util.function.Supplier<?>) call.getArgument(1)).get());
        changeTargetToSourceHandler = new ChangeTargetOfTargetSpellToSourceEffectHandler(
                gameQueryService, gameLogService, psychicBattleSupport, playerInputService,
                new SubjectResolutionService(gameQueryService, predicateEvaluationService, targetLegalityService),
                targetTriggers);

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
                Card redirectCard = createCard("Spellskite");
                UUID missingCardId = UUID.randomUUID();
                UUID sourcePermanentId = UUID.randomUUID();
                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, missingCardId, sourcePermanentId);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
            }

            @Test
            @DisplayName("Logs when target spell has no targets at all")
            void logsWhenTargetSpellHasNoTargets() {
                Card redirectCard = createCard("Spellskite");
                Card targetSpellCard = createCard("Wrath of God");
                StackEntry targetSpell = new StackEntry(StackEntryType.SORCERY_SPELL, targetSpellCard,
                        player2Id, "Wrath of God", List.of(), 0);
                addToStack(targetSpell);

                UUID sourcePermanentId = UUID.randomUUID();
                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, targetSpellCard.getId(), sourcePermanentId);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                assertThat(captureLogMessage()).contains("has no targets");
            }

            @Test
            @DisplayName("Logs when source permanent is no longer on the battlefield")
            void logsWhenSourcePermanentNotOnBattlefield() {
                Card redirectCard = createCard("Spellskite");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent target = createCreature("Grizzly Bears");
                gd.playerBattlefields.get(player2Id).add(target);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, target.getId());
                addToStack(targetSpell);

                UUID sourcePermanentId = UUID.randomUUID();
                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, targetSpellCard.getId(), sourcePermanentId);

                when(gameQueryService.findPermanentById(gd, sourcePermanentId)).thenReturn(null);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                assertThat(captureLogMessage()).contains("source permanent no longer on the battlefield");
            }

            @Test
            @DisplayName("Changes target to source when source is a valid new target")
            void changesTargetToSourceWhenValid() {
                Card redirectCard = createCard("Spellskite");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent originalTarget = createCreature("Grizzly Bears");
                Permanent sourcePermanent = createCreature("Spellskite");
                gd.playerBattlefields.get(player2Id).add(originalTarget);
                gd.playerBattlefields.get(player1Id).add(sourcePermanent);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, originalTarget.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, targetSpellCard.getId(), sourcePermanent.getId());

                when(gameQueryService.findPermanentById(gd, sourcePermanent.getId())).thenReturn(sourcePermanent);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                assertThat(targetSpell.getTargetId()).isEqualTo(sourcePermanent.getId());
                assertThat(captureLogMessage()).contains("target is changed to");
                verify(targetTriggers).checkChangedTargetTriggers(gd, targetSpell, List.of(originalTarget.getId()));
            }

            @Test
            @DisplayName("Logs when spell already targets the source permanent")
            void logsWhenSpellAlreadyTargetsSource() {
                Card redirectCard = createCard("Spellskite");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent sourcePermanent = createCreature("Spellskite");
                gd.playerBattlefields.get(player1Id).add(sourcePermanent);

                // Spell already targets the source permanent
                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, sourcePermanent.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, targetSpellCard.getId(), sourcePermanent.getId());

                when(gameQueryService.findPermanentById(gd, sourcePermanent.getId())).thenReturn(sourcePermanent);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                assertThat(targetSpell.getTargetId()).isEqualTo(sourcePermanent.getId());
                assertThat(captureLogMessage()).contains("already targets");
            }

            @Test
            @DisplayName("Logs when source is not a legal target for the spell")
            void logsWhenSourceIsNotLegalTarget() {
                Card redirectCard = createCard("Spellskite");
                Card targetSpellCard = createDamageSpellCard("Lightning Bolt", 3);
                Permanent originalTarget = createCreature("Grizzly Bears");
                Permanent sourcePermanent = createCreature("Spellskite");
                gd.playerBattlefields.get(player2Id).add(originalTarget);
                gd.playerBattlefields.get(player1Id).add(sourcePermanent);

                StackEntry targetSpell = spellEntry(targetSpellCard, player2Id, originalTarget.getId());
                addToStack(targetSpell);

                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, targetSpellCard.getId(), sourcePermanent.getId());

                when(gameQueryService.findPermanentById(gd, sourcePermanent.getId())).thenReturn(sourcePermanent);
                when(targetLegalityService.isLegalNewTarget(eq(gd), any(), eq(0), eq(sourcePermanent.getId())))
                        .thenReturn(false);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                // Target should remain unchanged
                assertThat(targetSpell.getTargetId()).isEqualTo(originalTarget.getId());
                assertThat(captureLogMessage()).contains("not a legal target");
            }

            @Test
            @DisplayName("Multi-target spell lets the controller choose which target changes to the source")
            void multiTargetSpellPromptsForTheTargetToChange() {
                Card redirectCard = createCard("Spellskite");
                Card targetSpellCard = createCard("Arc Trail");
                UUID target1 = UUID.randomUUID();
                UUID target2 = UUID.randomUUID();
                StackEntry targetSpell = new StackEntry(StackEntryType.INSTANT_SPELL, targetSpellCard,
                        player2Id, "Arc Trail", List.of(), 0, List.of(target1, target2));
                addToStack(targetSpell);

                Permanent sourcePermanent = createCreature("Spellskite");
                gd.playerBattlefields.get(player1Id).add(sourcePermanent);

                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, targetSpellCard.getId(), sourcePermanent.getId());

                when(gameQueryService.findPermanentById(gd, sourcePermanent.getId())).thenReturn(sourcePermanent);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                verify(playerInputService).beginAnyTargetChoice(eq(gd), eq(player1Id),
                        eq(List.of(target1, target2)), eq(List.of()), any(), anyString());
                assertThat(targetSpell.getTargetIds()).containsExactly(target1, target2);
            }

            @Test
            @DisplayName("Keeps a spell target when the source is not a legal one")
            void usesSpellTargetCheckWhenTargetSpellNeedsSpellTarget() {
                Card redirectCard = createCard("Spellskite");
                Card counterspellCard = createCard("Counterspell");
                counterspellCard.setType(CardType.INSTANT);
                counterspellCard.addSpellEffect(new CounterSpellEffect());

                Card spellOnStack = createCard("Giant Growth");
                StackEntry spellOnStackEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        spellOnStack, player2Id, "Giant Growth", List.of(), 0);
                gd.stack.add(spellOnStackEntry);

                // Counterspell targets Giant Growth on the stack
                StackEntry counterspellEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                        counterspellCard, player2Id, "Counterspell", counterspellCard.getCastingCostsAndSpellEffects(),
                        spellOnStack.getId(), Zone.STACK);
                addToStack(counterspellEntry);

                Permanent sourcePermanent = createCreature("Spellskite");
                gd.playerBattlefields.get(player1Id).add(sourcePermanent);

                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, counterspellCard.getId(), sourcePermanent.getId());

                when(gameQueryService.findPermanentById(gd, sourcePermanent.getId())).thenReturn(sourcePermanent);
                // Source permanent is not a valid spell target
                when(targetLegalityService.isLegalNewTarget(eq(gd), any(), eq(0), eq(sourcePermanent.getId())))
                        .thenReturn(false);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                // Target should remain unchanged
                assertThat(counterspellEntry.getTargetId()).isEqualTo(spellOnStack.getId());
                assertThat(captureLogMessage()).contains("not a legal target");
            }

            @Test
            @DisplayName("Keeps a graveyard target when the source is not a legal one")
            void usesGraveyardCheckWhenTargetSpellTargetsGraveyard() {
                Card redirectCard = createCard("Spellskite");
                Card graveyardSpellCard = createCard("Raise Dead");
                graveyardSpellCard.setType(CardType.SORCERY);
                ReturnCardFromGraveyardEffect graveyardEffect = ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                        .targetGraveyard(true)
                        .build();
                graveyardSpellCard.addSpellEffect(graveyardEffect);

                Card graveyardTarget = createCard("Grizzly Bears");
                graveyardTarget.setType(CardType.CREATURE);
                gd.playerGraveyards.get(player2Id).add(graveyardTarget);

                StackEntry graveyardSpell = new StackEntry(StackEntryType.SORCERY_SPELL,
                        graveyardSpellCard, player2Id, "Raise Dead", graveyardSpellCard.getCastingCostsAndSpellEffects(),
                        graveyardTarget.getId(), Zone.GRAVEYARD);
                addToStack(graveyardSpell);

                Permanent sourcePermanent = createCreature("Spellskite");
                gd.playerBattlefields.get(player1Id).add(sourcePermanent);

                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, graveyardSpellCard.getId(), sourcePermanent.getId());

                when(gameQueryService.findPermanentById(gd, sourcePermanent.getId())).thenReturn(sourcePermanent);
                // Source permanent is not a valid graveyard target
                when(targetLegalityService.isLegalNewTarget(eq(gd), any(), eq(0), eq(sourcePermanent.getId())))
                        .thenReturn(false);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                // Target should remain unchanged
                assertThat(graveyardSpell.getTargetId()).isEqualTo(graveyardTarget.getId());
                assertThat(captureLogMessage()).contains("not a legal target");
            }

            @Test
            @DisplayName("Doesn't redirect a spell whose only target is a card in a graveyard")
            void doesNotRedirectSpellWithOnlyTargetCardIds() {
                Card redirectCard = createCard("Spellskite");
                Card targetSpellCard = createCard("Surgical Extraction");
                StackEntry targetSpell = new StackEntry(StackEntryType.INSTANT_SPELL, targetSpellCard,
                        player2Id, "Surgical Extraction", List.of(), List.of(UUID.randomUUID()));
                addToStack(targetSpell);

                Permanent sourcePermanent = createCreature("Spellskite");
                gd.playerBattlefields.get(player1Id).add(sourcePermanent);

                StackEntry entry = redirectToSourceEntry(redirectCard, player1Id, targetSpellCard.getId(), sourcePermanent.getId());

                when(gameQueryService.findPermanentById(gd, sourcePermanent.getId())).thenReturn(sourcePermanent);

                when(targetLegalityService.isLegalNewTarget(eq(gd), any(), eq(0), eq(sourcePermanent.getId())))
                        .thenReturn(false);

                changeTargetToSourceHandler.resolve(gd, entry, new ChangeTargetOfTargetSpellToSourceEffect());

                assertThat(captureLogMessage()).contains("not a legal target");
            }
}
