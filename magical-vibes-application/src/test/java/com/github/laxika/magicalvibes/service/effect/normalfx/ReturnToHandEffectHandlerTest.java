package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.RemovalKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Consolidated handler-unit test for {@link ReturnToHandEffectHandler}, nested by the effect's subject (the permanents
 * {@link SubjectResolutionService} finds over the mocked queries).
 */
@ExtendWith(MockitoExtension.class)
class ReturnToHandEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private GameOutcomeService gameOutcomeService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private PlayerInteractionSupport playerInteractionSupport;
    @Mock private DrawService drawService;
    @Mock private com.github.laxika.magicalvibes.service.state.StateTriggerService stateTriggerService;

    private BounceSupport bounceSupport;
    private ReturnToHandEffectHandler handler;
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
        lenient().when(gameQueryService.opponentLifeLossMultiplier(eq(gd), any(UUID.class))).thenReturn(1);
        // A batch of returns leaves together inside the removal service's simultaneous scope: run the removals.
        lenient().doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return null;
        }).when(permanentRemovalService).performSimultaneousRemovals(any(), any(), any());
        lenient().doAnswer(invocation -> {
            invocation.<Runnable>getArgument(2).run();
            return null;
        }).when(permanentRemovalService).removeTogether(any(), any(), any());

        bounceSupport = new BounceSupport(gameQueryService, gameLogService,
                permanentRemovalService, stateTriggerService);
        LifeSupport lifeSupport = new LifeSupport(gameQueryService, gameLogService, permanentRemovalService, drawService);
        SubjectResolutionService subjectResolutionService = new SubjectResolutionService(gameQueryService,
                predicateEvaluationService, org.mockito.Mockito.mock(TargetLegalityService.class));
        handler = new ReturnToHandEffectHandler(gameQueryService, gameLogService, gameOutcomeService,
                permanentRemovalService, predicateEvaluationService, bounceSupport, playerInteractionSupport, lifeSupport,
                subjectResolutionService,
                new AmountEvaluationService(predicateEvaluationService,
                        gameQueryService));
    }

    /** The mocked predicate service answers the Aura filter the way the real one does for these test cards. */
    private void stubAuraPredicate() {
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                eq(new PermanentHasSubtypePredicate(CardSubtype.AURA)), any()))
                .thenAnswer(invocation -> invocation.<Permanent>getArgument(0).getCard().isAura());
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

    private Permanent createArtifact(String name) {
        Card card = createCard(name);
        card.setType(CardType.ARTIFACT);
        return new Permanent(card);
    }

    private Permanent createEnchantment(String name) {
        Card card = createCard(name);
        card.setType(CardType.ENCHANTMENT);
        return new Permanent(card);
    }

    private Permanent createLand(String name) {
        Card card = createCard(name);
        card.setType(CardType.LAND);
        return new Permanent(card);
    }

    private StackEntry entryWithSource(Card card, UUID controllerId, List<CardEffect> effects, UUID sourcePermanentId) {
        return TestStackDoor.triggered(card, controllerId,
                card.getName() + " trigger", effects, (UUID) null, sourcePermanentId);
    }

    private StackEntry entryWithTarget(Card card, UUID controllerId, List<CardEffect> effects, UUID targetId) {
        return TestStackDoor.triggered(card, controllerId,
                card.getName(), effects, 0, targetId, null);
    }

    @Nested
    @DisplayName("Target subject")
    class Target {

        @Test
        @DisplayName("Remembers the controller before a target leaves the battlefield")
        void remembersControllerBeforeReturningTarget() {
            Card card = createCard("Boomerang");
            Permanent target = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(target);
            ReturnToHandEffect effect = ReturnToHandEffect.target();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenAnswer(
                    invocation -> gd.playerBattlefields.get(player2Id).contains(target) ? player2Id : null);
            when(permanentRemovalService.removePermanentToHand(gd, target)).thenAnswer(
                    invocation -> gd.playerBattlefields.get(player2Id).remove(target));

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerBattlefields.get(player2Id)).doesNotContain(target);
            assertThat(entry.getRemovedPermanentControllers()).containsEntry(target.getId(), player2Id);
        }

        @Test
        @DisplayName("Does not remember a target's controller when the return fails")
        void doesNotRememberControllerWhenReturnFails() {
            Card card = createCard("Boomerang");
            Permanent target = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(target);
            ReturnToHandEffect effect = ReturnToHandEffect.target();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(permanentRemovalService.removePermanentToHand(gd, target)).thenReturn(false);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerBattlefields.get(player2Id)).contains(target);
            assertThat(entry.getRemovedPermanentControllers()).isEmpty();
        }

        @Test
        @DisplayName("Returns target permanent to its owner's hand")
        void returnsTargetPermanentToHand() {
            Card card = createCard("Boomerang");
            Permanent target = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(target);

            ReturnToHandEffect effect = ReturnToHandEffect.target();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(permanentRemovalService.removePermanentToHand(gd, target)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, target);
            verify(permanentRemovalService).removeOrphanedAuras(gd);
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Grizzly Bears is returned to its owner's hand.")));
        }

        @Test
        @DisplayName("A melded permanent, which puts its two cards into the hand, is recorded as returned with both cards")
        void meldedPermanentIsRecordedWithBothCards() {
            Card card = createCard("Boomerang");
            Permanent melded = createCreature("Chittering Host");
            Card first = createCard("Graf Rats");
            Card second = createCard("Midnight Scavengers");
            melded.getMeldComponentCards().addAll(List.of(first, second));
            gd.playerBattlefields.get(player1Id).add(melded);
            gd.playerHands.put(player1Id, new ArrayList<>());
            ReturnToHandEffect effect = ReturnToHandEffect.target();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), melded.getId());

            when(gameQueryService.findPermanentById(gd, melded.getId())).thenAnswer(
                    invocation -> gd.playerBattlefields.get(player1Id).contains(melded) ? melded : null);
            when(permanentRemovalService.removePermanentToHand(gd, melded)).thenAnswer(invocation -> {
                gd.playerBattlefields.get(player1Id).remove(melded);
                gd.playerHands.get(player1Id).addAll(List.of(first, second));
                return true;
            });

            handler.resolve(gd, entry, effect);

            StepOutcome returned = entry.getResolutionResults().outcome(StepKind.RETURN);
            assertThat(returned.objectIds()).containsExactly(melded.getId());
            assertThat(returned.playerIds()).containsExactly(player1Id);
            assertThat(returned.movedCards()).extracting(MovedCard::cardId)
                    .containsExactlyInAnyOrder(first.getId(), second.getId());
        }

        @Test
        @DisplayName("Skips when target is removed before resolution")
        void skipsWhenTargetRemoved() {
            Card card = createCard("Boomerang");
            UUID targetId = UUID.randomUUID();

            ReturnToHandEffect effect = ReturnToHandEffect.target();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), targetId);

            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(null);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
            verify(permanentRemovalService).removeOrphanedAuras(gd);
        }

        @Test
        @DisplayName("No-ops when any-number / up-to targets choose zero")
        void noOpsWhenZeroTargetsChosen() {
            Card card = createCard("Leave");
            ReturnToHandEffect effect = ReturnToHandEffect.target();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), null);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
            verify(permanentRemovalService).removeOrphanedAuras(gd);
        }

        @Test
        @DisplayName("Controller loses life when lifeLoss is set (Vapor Snag)")
        void controllerLosesLifeWhenLifeLossSet() {
            Card card = createCard("Vapor Snag");
            Permanent target = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(target);
            gd.playerLifeTotals.put(player2Id, 20);

            ReturnToHandEffect effect = ReturnToHandEffect.targetAndControllerLosesLife(1);
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(gameQueryService.canPlayerLoseLife(gd, player2Id)).thenReturn(true);
            when(permanentRemovalService.removePermanentToHand(gd, target)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerLifeTotals.get(player2Id)).isEqualTo(19);
            verify(gameOutcomeService).checkWinCondition(gd);
        }

        @Test
        @DisplayName("As a resolution step, the controller's life loss is the next step after the bounce")
        void controllerLifeLossIsNextStepWhenResolvingAsStep() {
            Card card = createCard("Vapor Snag");
            Permanent target = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(target);
            gd.playerLifeTotals.put(player2Id, 20);

            ReturnToHandEffect effect = ReturnToHandEffect.targetAndControllerLosesLife(1);
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), target.getId());
            entry.setResolvingEffectIndex(0);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(permanentRemovalService.removePermanentToHand(gd, target)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerLifeTotals.get(player2Id)).isEqualTo(20);
            assertThat(entry.getEffectsToResolve())
                    .containsExactly(effect, new PlayersLoseLifeEffect(Map.of(player2Id, 1)));
        }

        @Test
        @DisplayName("Life loss is skipped when player's life total can't change")
        void lifeLossSkippedWhenLifeCantChange() {
            Card card = createCard("Vapor Snag");
            Permanent target = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(target);
            gd.playerLifeTotals.put(player2Id, 20);

            ReturnToHandEffect effect = ReturnToHandEffect.targetAndControllerLosesLife(1);
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(gameQueryService.canPlayerLoseLife(gd, player2Id)).thenReturn(false);
            when(permanentRemovalService.removePermanentToHand(gd, target)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            assertThat(gd.playerLifeTotals.get(player2Id)).isEqualTo(20);
            verify(gameLogService).append(eq(gd), eq(GameLog.text("Player2's life total can't change.")));
        }

        @Test
        @DisplayName("Controller draws when drawCount is set (Call to Heel)")
        void controllerDrawsWhenDrawCountSet() {
            Card card = createCard("Call to Heel");
            Permanent target = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(target);

            ReturnToHandEffect effect = ReturnToHandEffect.targetAndControllerDraws(1);
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);
            when(permanentRemovalService.removePermanentToHand(gd, target)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(playerInteractionSupport).applyDrawCards(gd, player2Id, 1);
        }
    }

    @Nested
    @DisplayName("Target spell or permanent")
    class TargetSpellOrPermanent {

        private StackEntry castSpell(UUID controllerId) {
            Card spellCard = createCard("Shock");
            spellCard.setType(CardType.INSTANT);
            spellCard.setOwnerId(controllerId);
            StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, spellCard, controllerId,
                    spellCard.getName(), List.of());
            gd.stack.addLast(spell);
            gd.playerHands.put(controllerId, new ArrayList<>());
            return spell;
        }

        @Test
        @DisplayName("Returns a target spell's card to its owner's hand and records it as the RETURN step's card")
        void returnsTargetSpellAndRecordsItsCard() {
            StackEntry spell = castSpell(player2Id);
            UUID spellId = spell.getCard().getId();
            ReturnToHandEffect effect = ReturnToHandEffect.targetSpellOrPermanent(null);
            StackEntry entry = entryWithTarget(createCard("Venser, Shaper Savant"), player1Id, List.of(effect),
                    spellId);

            handler.resolve(gd, entry, effect);

            assertThat(gd.stack).doesNotContain(spell);
            assertThat(gd.playerHands.get(player2Id)).containsExactly(spell.getPhysicalCard());
            StepOutcome returned = entry.getResolutionResults().outcome(StepKind.RETURN);
            assertThat(returned.objectIds()).containsExactly(spellId);
            assertThat(returned.playerIds()).containsExactly(player2Id);
            assertThat(returned.movedCards()).extracting(MovedCard::cardId)
                    .containsExactly(spell.getPhysicalCard().getId());
        }

        @Test
        @DisplayName("A copy of a spell leaves the stack but becomes no card in a hand (CR 707.10a)")
        void copyOfSpellBecomesNoCard() {
            StackEntry spell = castSpell(player2Id);
            spell.setCopy(true);
            ReturnToHandEffect effect = ReturnToHandEffect.targetSpellOrPermanent(null);
            StackEntry entry = entryWithTarget(createCard("Venser, Shaper Savant"), player1Id, List.of(effect),
                    spell.getCard().getId());

            handler.resolve(gd, entry, effect);

            assertThat(gd.stack).doesNotContain(spell);
            assertThat(gd.playerHands.get(player2Id)).isEmpty();
            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN).movedCards()).isEmpty();
        }

        @Test
        @DisplayName("A plain target return leaves a spell it can't target alone")
        void plainTargetReturnIgnoresSpells() {
            StackEntry spell = castSpell(player2Id);
            ReturnToHandEffect effect = ReturnToHandEffect.target();
            StackEntry entry = entryWithTarget(createCard("Boomerang"), player1Id, List.of(effect),
                    spell.getCard().getId());

            handler.resolve(gd, entry, effect);

            assertThat(gd.stack).contains(spell);
            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN).happened()).isFalse();
        }

        @Test
        @DisplayName("Declares a target that is a filtered permanent or a spell")
        void declaresPermanentOrSpellTarget() {
            ReturnToHandEffect effect = ReturnToHandEffect.targetSpellOrPermanent(new PermanentIsCreaturePredicate());

            assertThat(effect.targetSpec().admits(TargetPredicate.Kind.SPELL)).isTrue();
            assertThat(effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)).isTrue();
            assertThat(effect.removalKind()).isEqualTo(RemovalKind.BOUNCE);
        }
    }

    @Nested
    @DisplayName("Source subject")
    class Self {

        @Test
        @DisplayName("Returns the source permanent to its owner's hand")
        void returnsPermanentToOwnersHand() {
            Card card = createCard("Viashino Sandscout");
            Permanent permanent = createCreature("Viashino Sandscout");
            gd.playerBattlefields.get(player1Id).add(permanent);

            ReturnToHandEffect effect = ReturnToHandEffect.self();
            StackEntry entry = entryWithSource(card, player1Id, List.of(effect), permanent.getId());

            when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(player1Id);
            when(permanentRemovalService.removePermanentToHand(gd, permanent)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            assertThat(entry.getRemovedPermanentControllers()).containsEntry(permanent.getId(), player1Id);
            verify(permanentRemovalService).removePermanentToHand(gd, permanent);
            verify(permanentRemovalService).removeOrphanedAuras(gd);
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Viashino Sandscout is returned to its owner's hand.")));
        }

        @Test
        @DisplayName("Does nothing when the permanent is already removed from the battlefield")
        void doesNothingWhenAlreadyRemoved() {
            Card card = createCard("Viashino Sandscout");
            UUID sourcePermanentId = UUID.randomUUID();

            ReturnToHandEffect effect = ReturnToHandEffect.self();
            StackEntry entry = entryWithSource(card, player1Id, List.of(effect), sourcePermanentId);

            when(gameQueryService.findPermanentById(gd, sourcePermanentId)).thenReturn(null);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Viashino Sandscout is no longer on the battlefield.")));
        }
    }

    @Nested
    @DisplayName("Attached subject")
    class Enchanted {

        @Test
        @DisplayName("Returns the permanent the source Aura is attached to")
        void returnsEnchantedPermanent() {
            Card auraCard = createCard("Sun Clasp");
            Permanent aura = createEnchantment("Sun Clasp");
            Permanent host = createCreature("Grizzly Bears");
            aura.setAttachedTo(host.getId());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(aura);

            ReturnToHandEffect effect = ReturnToHandEffect.enchanted();
            StackEntry entry = entryWithSource(auraCard, player1Id, List.of(effect), aura.getId());

            when(gameQueryService.findPermanentById(gd, aura.getId())).thenReturn(aura);
            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(permanentRemovalService.removePermanentToHand(gd, host)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, host);
            verify(permanentRemovalService).removeOrphanedAuras(gd);
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) ->
                    e.plainText().equals("Grizzly Bears is returned to its owner's hand.")));
        }

        @Test
        @DisplayName("Does nothing when the Aura is unattached")
        void doesNothingWhenUnattached() {
            Card auraCard = createCard("Sun Clasp");
            Permanent aura = createEnchantment("Sun Clasp");
            gd.playerBattlefields.get(player1Id).add(aura);

            ReturnToHandEffect effect = ReturnToHandEffect.enchanted();
            StackEntry entry = entryWithSource(auraCard, player1Id, List.of(effect), aura.getId());

            when(gameQueryService.findPermanentById(gd, aura.getId())).thenReturn(aura);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
        }

        @Test
        @DisplayName("Returns the enchanted permanent and every Aura attached to it")
        void returnsEnchantedPermanentAndAttachedAuras() {
            Card auraCard = createCard("Mark of Eviction");
            Permanent sourceAura = createAura("Mark of Eviction", null);
            Permanent host = createCreature("Grizzly Bears");
            sourceAura.setAttachedTo(host.getId());
            Permanent ownAura = createAura("Armor of Faith", host.getId());
            Permanent opponentAura = createAura("Essence Flare", host.getId());
            gd.playerBattlefields.get(player1Id).add(sourceAura);
            gd.playerBattlefields.get(player1Id).add(ownAura);
            gd.playerBattlefields.get(player2Id).add(host);
            gd.playerBattlefields.get(player2Id).add(opponentAura);

            ReturnToHandEffect effect = ReturnToHandEffect.enchantedAndAuras();
            StackEntry entry = entryWithSource(auraCard, player1Id, List.of(effect), sourceAura.getId());

            stubAuraPredicate();
            when(gameQueryService.findPermanentById(gd, sourceAura.getId())).thenReturn(sourceAura);
            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(gameQueryService.findPermanentById(gd, ownAura.getId())).thenReturn(ownAura);
            when(gameQueryService.findPermanentById(gd, opponentAura.getId())).thenReturn(opponentAura);
            when(permanentRemovalService.removePermanentToHand(eq(gd), any())).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, sourceAura);
            verify(permanentRemovalService).removePermanentToHand(gd, ownAura);
            verify(permanentRemovalService).removePermanentToHand(gd, opponentAura);
            verify(permanentRemovalService).removePermanentToHand(gd, host);
            verify(permanentRemovalService).removeOrphanedAuras(gd);
        }

        private Permanent createAura(String name, UUID attachedTo) {
            Card card = createCard(name);
            card.setType(CardType.ENCHANTMENT);
            card.setSubtypes(List.of(CardSubtype.AURA));
            Permanent permanent = new Permanent(card);
            permanent.setAttachedTo(attachedTo);
            return permanent;
        }
    }

    @Nested
    @DisplayName("Every matching permanent on the battlefield")
    class AllMatching {

        @Test
        @DisplayName("Returns every permanent the filter matches, across all battlefields")
        void returnsFilterMatchingPermanents() {
            Card card = createCard("Evacuation");
            Permanent match1 = createCreature("Grizzly Bears");
            Permanent match2 = createCreature("Serra Angel");
            Permanent nonMatch = createEnchantment("Glorious Anthem");
            gd.playerBattlefields.get(player1Id).add(match1);
            gd.playerBattlefields.get(player1Id).add(nonMatch);
            gd.playerBattlefields.get(player2Id).add(match2);

            ReturnToHandEffect effect = ReturnToHandEffect.allPermanentsMatching(new PermanentIsCreaturePredicate());
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), null);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(match1), any(), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(match2), any(), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(nonMatch), any(), any())).thenReturn(false);
            when(gameQueryService.findPermanentController(gd, match1.getId())).thenReturn(player1Id);
            when(gameQueryService.findPermanentController(gd, match2.getId())).thenReturn(player2Id);
            when(permanentRemovalService.removePermanentToHand(eq(gd), any())).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, match1);
            verify(permanentRemovalService).removePermanentToHand(gd, match2);
            verify(permanentRemovalService, never()).removePermanentToHand(gd, nonMatch);
            verify(permanentRemovalService).removeOrphanedAuras(gd);
            assertThat(entry.getRemovedPermanentControllers())
                    .containsEntry(match1.getId(), player1Id)
                    .containsEntry(match2.getId(), player2Id)
                    .doesNotContainKey(nonMatch.getId());
        }

        @Test
        @DisplayName("A null filter matches every permanent")
        void nullFilterReturnsEveryPermanent() {
            Card card = createCard("Cataclysmic Bounce");
            Permanent creature = createCreature("Grizzly Bears");
            Permanent land = createLand("Island");
            Permanent artifact = createArtifact("Icy Manipulator");
            gd.playerBattlefields.get(player1Id).add(creature);
            gd.playerBattlefields.get(player1Id).add(land);
            gd.playerBattlefields.get(player2Id).add(artifact);

            ReturnToHandEffect effect = ReturnToHandEffect.allPermanentsMatching(null);
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), null);

            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                    any(PermanentTruePredicate.class), any())).thenReturn(true);
            when(permanentRemovalService.removePermanentToHand(eq(gd), any())).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, creature);
            verify(permanentRemovalService).removePermanentToHand(gd, land);
            verify(permanentRemovalService).removePermanentToHand(gd, artifact);
            verify(permanentRemovalService).removeOrphanedAuras(gd);
        }

        @Test
        @DisplayName("Works with empty battlefields without crashing")
        void worksWithEmptyBattlefields() {
            Card card = createCard("Evacuation");
            ReturnToHandEffect effect = ReturnToHandEffect.allPermanentsMatching(new PermanentIsCreaturePredicate());
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), null);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
            verify(permanentRemovalService, never()).removeOrphanedAuras(any());
        }

        @Test
        @DisplayName("Passes the source permanent snapshot to the predicate context")
        void passesSourcePermanentSnapshotToPredicateContext() {
            Card card = createCard("Waterspout Elemental");
            Permanent source = createCreature("Waterspout Elemental");
            Permanent other = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(other);

            ReturnToHandEffect effect = ReturnToHandEffect.allPermanentsMatching(
                    new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()));
            StackEntry entry = entryWithSource(card, player1Id, List.of(effect), source.getId());
            entry.setSourcePermanentSnapshot(new Permanent(source));

            when(predicateEvaluationService.matchesPermanentPredicate(eq(source), any(), any())).thenReturn(false);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(other), any(), any())).thenReturn(true);
            when(permanentRemovalService.removePermanentToHand(gd, other)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            ArgumentCaptor<FilterContext> contextCaptor = ArgumentCaptor.forClass(FilterContext.class);
            verify(predicateEvaluationService).matchesPermanentPredicate(eq(other), any(), contextCaptor.capture());
            assertThat(contextCaptor.getValue().sourcePermanentSnapshot().getId()).isEqualTo(source.getId());
            verify(permanentRemovalService, never()).removePermanentToHand(gd, source);
            verify(permanentRemovalService).removePermanentToHand(gd, other);
        }
    }

    @Nested
    @DisplayName("Permanents target player controls (River's Rebuke)")
    class TargetPlayersPermanents {

        @Test
        @DisplayName("Returns the matching permanents the target player controls")
        void returnsMatchingControlledPermanents() {
            Card card = createCard("River's Rebuke");
            Permanent nonland = createCreature("Grizzly Bears");
            Permanent land = createLand("Island");
            gd.playerBattlefields.get(player2Id).add(nonland);
            gd.playerBattlefields.get(player2Id).add(land);

            ReturnToHandEffect effect = ReturnToHandEffect.permanentsTargetPlayerControls(
                    new PermanentNotPredicate(new PermanentIsLandPredicate()));
            assertThat(effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)).isTrue();

            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), player2Id);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(nonland), any(), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(land), any(), any())).thenReturn(false);
            when(permanentRemovalService.removePermanentToHand(gd, nonland)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, nonland);
            verify(permanentRemovalService, never()).removePermanentToHand(gd, land);
            verify(permanentRemovalService).removeOrphanedAuras(gd);
        }

        @Test
        @DisplayName("No-op when target player is unknown")
        void noOpWhenTargetUnknown() {
            Card card = createCard("River's Rebuke");
            ReturnToHandEffect effect = ReturnToHandEffect.permanentsTargetPlayerControls(
                    new PermanentNotPredicate(new PermanentIsLandPredicate()));
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), UUID.randomUUID());

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
        }
    }

    @Nested
    @DisplayName("Permanents target player owns (Hurkyl's Recall)")
    class TargetPlayersOwned {

        @Test
        @DisplayName("Returns the matching permanents the target player owns")
        void returnsOwnedArtifacts() {
            Card card = createCard("Hurkyl's Recall");
            Permanent artifact1 = createArtifact("Angel's Feather");
            Permanent artifact2 = createArtifact("Icy Manipulator");
            Permanent creature = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player2Id).add(artifact1);
            gd.playerBattlefields.get(player2Id).add(artifact2);
            gd.playerBattlefields.get(player2Id).add(creature);

            ReturnToHandEffect effect = ReturnToHandEffect.permanentsTargetPlayerOwns(new PermanentIsArtifactPredicate());
            assertThat(effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)).isTrue();

            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), player2Id);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(artifact1), any(), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(artifact2), any(), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(creature), any(), any())).thenReturn(false);
            when(permanentRemovalService.removePermanentToHand(eq(gd), any())).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, artifact1);
            verify(permanentRemovalService).removePermanentToHand(gd, artifact2);
            verify(permanentRemovalService, never()).removePermanentToHand(gd, creature);
        }

        @Test
        @DisplayName("Reads the card's owner, not the player it entered under (CR 108.3)")
        void readsCardOwnerNotEnteringController() {
            Card card = createCard("Hurkyl's Recall");
            // Put onto player2's battlefield under player2's control, but player1 owns the card.
            Card borrowedCard = createCard("Icy Manipulator");
            borrowedCard.setType(CardType.ARTIFACT);
            borrowedCard.setOwnerId(player1Id);
            Permanent borrowed = new Permanent(borrowedCard);
            gd.playerBattlefields.get(player2Id).add(borrowed);

            ReturnToHandEffect effect = ReturnToHandEffect.permanentsTargetPlayerOwns(new PermanentIsArtifactPredicate());
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), player1Id);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(borrowed), any(), any())).thenReturn(true);
            when(permanentRemovalService.removePermanentToHand(gd, borrowed)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, borrowed);
        }

        @Test
        @DisplayName("Owner-based: a stolen artifact on the target's battlefield (owned by someone else) is not returned")
        void stolenArtifactNotReturned() {
            Card card = createCard("Hurkyl's Recall");
            // Icy Manipulator on player1's battlefield but owned by player2 (stolen).
            Permanent stolen = createArtifact("Icy Manipulator");
            gd.playerBattlefields.get(player1Id).add(stolen);
            gd.stolenCreatures.put(stolen.getId(), player2Id);
            // An artifact player1 both controls and owns.
            Permanent ownArtifact = createArtifact("Angel's Feather");
            gd.playerBattlefields.get(player1Id).add(ownArtifact);

            ReturnToHandEffect effect = ReturnToHandEffect.permanentsTargetPlayerOwns(new PermanentIsArtifactPredicate());
            // Target player1 — should return artifacts player1 owns.
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), player1Id);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(ownArtifact), any(), any())).thenReturn(true);
            when(permanentRemovalService.removePermanentToHand(gd, ownArtifact)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, ownArtifact);
            verify(permanentRemovalService, never()).removePermanentToHand(gd, stolen);
        }
    }

    @Nested
    @DisplayName("Granting Equipment (Trusty Boomerang)")
    class GrantingEquipment {

        @Test
        @DisplayName("Returns the Equipment the activation bound as the granter, not the equipped creature")
        void returnsBoundGranter() {
            Card card = createCard("Trusty Boomerang");
            Permanent creature = createCreature("Grizzly Bears");
            Permanent equipment = createArtifact("Trusty Boomerang");
            gd.playerBattlefields.get(player1Id).add(creature);
            gd.playerBattlefields.get(player1Id).add(equipment);

            ReturnToHandEffect effect = ReturnToHandEffect.grantingEquipment()
                    .withSubject(Subjects.granter(equipment.getId()));
            StackEntry entry = entryWithSource(card, player1Id, List.of(effect), creature.getId());

            when(gameQueryService.findPermanentById(gd, equipment.getId())).thenReturn(equipment);
            when(permanentRemovalService.removePermanentToHand(gd, equipment)).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, equipment);
            verify(permanentRemovalService, never()).removePermanentToHand(gd, creature);
        }

        @Test
        @DisplayName("Does nothing when no granting permanent was recorded")
        void noGranterRecorded() {
            Card card = createCard("Trusty Boomerang");
            Permanent creature = createCreature("Grizzly Bears");
            gd.playerBattlefields.get(player1Id).add(creature);

            ReturnToHandEffect effect = ReturnToHandEffect.grantingEquipment();
            StackEntry entry = entryWithSource(card, player1Id, List.of(effect), creature.getId());

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
        }
    }

    @Nested
    @DisplayName("Auras attached to the target (Scarab of the Unseen)")
    class AurasAttachedToTarget {

        @Test
        @DisplayName("Returns every Aura attached to the target, whoever controls it, and leaves the target alone")
        void returnsAttachedAuras() {
            Card card = createCard("Scarab of the Unseen");
            Permanent host = createCreature("Grizzly Bears");
            Permanent ownAura = createAura("Holy Strength", host.getId());
            Permanent opponentAura = createAura("Giant Strength", host.getId());
            Permanent elsewhereAura = createAura("Unholy Strength", UUID.randomUUID());
            gd.playerBattlefields.get(player1Id).add(host);
            gd.playerBattlefields.get(player1Id).add(ownAura);
            gd.playerBattlefields.get(player2Id).add(opponentAura);
            gd.playerBattlefields.get(player2Id).add(elsewhereAura);

            ReturnToHandEffect effect = ReturnToHandEffect.aurasAttachedToTarget();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), host.getId());

            stubAuraPredicate();
            when(gameQueryService.findPermanentById(gd, host.getId())).thenReturn(host);
            when(permanentRemovalService.removePermanentToHand(eq(gd), any())).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService).removePermanentToHand(gd, ownAura);
            verify(permanentRemovalService).removePermanentToHand(gd, opponentAura);
            verify(permanentRemovalService, never()).removePermanentToHand(gd, elsewhereAura);
            verify(permanentRemovalService, never()).removePermanentToHand(gd, host);
        }

        @Test
        @DisplayName("No-op when the targeted permanent has left the battlefield")
        void noOpWhenTargetGone() {
            Card card = createCard("Scarab of the Unseen");
            UUID goneId = UUID.randomUUID();
            Permanent orphanAura = createAura("Holy Strength", goneId);
            gd.playerBattlefields.get(player1Id).add(orphanAura);

            ReturnToHandEffect effect = ReturnToHandEffect.aurasAttachedToTarget();
            StackEntry entry = entryWithTarget(card, player1Id, List.of(effect), goneId);

            when(gameQueryService.findPermanentById(gd, goneId)).thenReturn(null);

            handler.resolve(gd, entry, effect);

            verify(permanentRemovalService, never()).removePermanentToHand(any(), any());
        }

        private Permanent createAura(String name, UUID attachedTo) {
            Card card = createCard(name);
            card.setType(CardType.ENCHANTMENT);
            card.setSubtypes(List.of(CardSubtype.AURA));
            Permanent permanent = new Permanent(card);
            permanent.setAttachedTo(attachedTo);
            return permanent;
        }
    }
}
