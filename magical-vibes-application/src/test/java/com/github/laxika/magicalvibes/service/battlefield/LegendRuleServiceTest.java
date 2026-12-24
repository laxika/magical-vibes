package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.HasAllCardNamesEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleWhenExactlyTwoSameNameEffect;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static com.github.laxika.magicalvibes.testutil.AskedChoices.lastPermanentChoiceContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LegendRuleServiceTest {

    @Mock
    private PlayerInputService playerInputService;

    @Mock
    private GameQueryService gameQueryService;

    @InjectMocks
    private LegendRuleService svc;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<java.util.function.Supplier<?>>getArgument(1).get());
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

        lenient().when(gameQueryService.hasEffectiveSupertype(any(), any(), any()))
                .thenAnswer(invocation -> ((Permanent) invocation.getArgument(1)).getCard()
                        .getSupertypes().contains(invocation.getArgument(2)));
        // Names and static abilities come from the printed cards: no copy or text-changing effects here.
        lenient().when(gameQueryService.namesOf(any(GameData.class), any(Permanent.class)))
                .thenAnswer(invocation -> CardNames.of(((Permanent) invocation.getArgument(1)).getCard()));
        lenient().when(gameQueryService.getActiveStaticEffects(any(), any(Permanent.class)))
                .thenAnswer(invocation -> ((Permanent) invocation.getArgument(1)).getCard().getStaticEffects());
        lenient().when(gameQueryService.activeStaticEffects(any(), any(Class.class)))
                .thenAnswer(invocation -> activeStaticEffects(gd.orderedPlayerIds, invocation.getArgument(1)));
        lenient().when(gameQueryService.staticSubjectNames(any(), any(), any(), any(), any(), any()))
                .thenAnswer(invocation -> staticSubjectNames(invocation.getArgument(2), invocation.getArgument(3),
                        invocation.getArgument(4), invocation.getArgument(5)));
        lenient().when(gameQueryService.activeStaticEffects(any(), any(UUID.class), any(Class.class)))
                .thenAnswer(invocation -> activeStaticEffects(List.of(invocation.<UUID>getArgument(1)),
                        invocation.getArgument(2)));
    }

    /**
     * A static set's membership as the resolver judges it, for the sets these tests use: "you" or "each player" with a
     * true, creature, token or all-of filter read from the printed cards.
     */
    private boolean staticSubjectNames(UUID sourceControllerId, UUID targetControllerId, Permanent target,
                                       PermanentSubject subject) {
        PermanentSubject.ControlledBy set = (PermanentSubject.ControlledBy) subject;
        boolean onBattlefield = !(set.players() instanceof PlayerSubject.You)
                || sourceControllerId.equals(targetControllerId);
        return onBattlefield && matches(target, set.filter());
    }

    private boolean matches(Permanent target, PermanentPredicate filter) {
        return switch (filter) {
            case PermanentTruePredicate ignored -> true;
            case PermanentIsCreaturePredicate ignored -> gameQueryService.isCreature(gd, target);
            case PermanentIsTokenPredicate ignored -> target.getCard().isToken();
            case PermanentAllOfPredicate allOf -> allOf.predicates().stream().allMatch(part -> matches(target, part));
            default -> throw new UnsupportedOperationException(filter.toString());
        };
    }

    /** The static effects of {@code type} printed on the given players' permanents, as GameQueryService walks them. */
    private List<GameQueryService.ActiveStaticEffect<CardEffect>> activeStaticEffects(List<UUID> controllerIds,
                                                                                       Class<?> type) {
        List<GameQueryService.ActiveStaticEffect<CardEffect>> found = new ArrayList<>();
        for (UUID controllerId : controllerIds) {
            for (Permanent permanent : gd.playerBattlefields.get(controllerId)) {
                permanent.getCard().getStaticEffects().stream()
                        .filter(type::isInstance)
                        .forEach(effect -> found.add(
                                new GameQueryService.ActiveStaticEffect<>(effect, permanent, controllerId)));
            }
        }
        return found;
    }

    // ===== Helper methods =====

    private Card createLegendaryCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setSupertypes(EnumSet.of(CardSupertype.LEGENDARY));
        card.setManaCost("");
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Card createCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("");
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Permanent addPermanent(UUID playerId, Card card) {
        Permanent perm = new Permanent(card);
        gd.playerBattlefields.get(playerId).add(perm);
        return perm;
    }

    @Nested
    @DisplayName("No legend rule violation")
    class NoViolation {

        @Test
        @DisplayName("Returns false when battlefield is empty")
        void returnsFalseWhenBattlefieldEmpty() {
            boolean result = svc.checkLegendRule(gd, player1Id);

            assertThat(result).isFalse();
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }

        @Test
        @DisplayName("Returns false with a single legendary permanent")
        void returnsFalseWithSingleLegendary() {
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            boolean result = svc.checkLegendRule(gd, player1Id);

            assertThat(result).isFalse();
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }

        @Test
        @DisplayName("Returns false with only non-legendary permanents")
        void returnsFalseWithNonLegendary() {
            addPermanent(player1Id, createCreature("Grizzly Bears"));
            addPermanent(player1Id, createCreature("Grizzly Bears"));

            boolean result = svc.checkLegendRule(gd, player1Id);

            assertThat(result).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }

        @Test
        @DisplayName("Returns false with two legendary permanents that have no name (CR 201.2a)")
        void returnsFalseWithNamelessLegendaries() {
            addPermanent(player1Id, createLegendaryCreature(null));
            addPermanent(player1Id, createLegendaryCreature(null));

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }

        @Test
        @DisplayName("A legendary permanent with all card names has the same name as each other one, which differ")
        void comparesEveryCardNameWithEachLegend() {
            Card everyName = createLegendaryCreature("Impostor");
            everyName.addStaticEffect(new HasAllCardNamesEffect());
            Permanent first = addPermanent(player1Id, everyName);
            addPermanent(player1Id, createLegendaryCreature("Legend A"));
            addPermanent(player1Id, createLegendaryCreature("Legend B"));

            assertThat(svc.checkLegendRule(gd, player1Id)).isTrue();
            verify(playerInputService).beginRulePermanentChoice(any(), any(),
                    argThat(ids -> ids.size() == 2 && ids.contains(first.getId())), any(), anyString());
        }

        @Test
        @DisplayName("Returns false with two different legendary permanents")
        void returnsFalseWithDifferentLegendaries() {
            addPermanent(player1Id, createLegendaryCreature("Legend A"));
            addPermanent(player1Id, createLegendaryCreature("Legend B"));

            boolean result = svc.checkLegendRule(gd, player1Id);

            assertThat(result).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }

        @Test
        @DisplayName("Does not trigger when the same legendary is controlled by different players")
        void noTriggerAcrossPlayers() {
            addPermanent(player1Id, createLegendaryCreature("Shared Legend"));
            addPermanent(player2Id, createLegendaryCreature("Shared Legend"));

            boolean result1 = svc.checkLegendRule(gd, player1Id);
            boolean result2 = svc.checkLegendRule(gd, player2Id);

            assertThat(result1).isFalse();
            assertThat(result2).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }
    }

    @Nested
    @DisplayName("Legend rule exemption (Brothers Yamazaki)")
    class Exemption {

        private Card exemptLegend() {
            Card card = createLegendaryCreature("Brothers Yamazaki");
            card.addStaticEffect(new IgnoreLegendRuleWhenExactlyTwoSameNameEffect());
            return card;
        }

        @Test
        @DisplayName("Exactly two on the battlefield are exempt")
        void exactlyTwoAreExempt() {
            addPermanent(player1Id, exemptLegend());
            addPermanent(player1Id, exemptLegend());

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }

        @Test
        @DisplayName("A third copy anywhere on the battlefield switches the exemption back off")
        void thirdCopyEndsExemption() {
            addPermanent(player1Id, exemptLegend());
            addPermanent(player1Id, exemptLegend());
            addPermanent(player2Id, exemptLegend());

            assertThat(svc.checkLegendRule(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("One copy's exemption also protects an exactly-two same-named copy that lacks the ability")
        void exemptionProtectsSameNamedCopyWithoutIt() {
            addPermanent(player1Id, exemptLegend());
            addPermanent(player1Id, createLegendaryCreature("Brothers Yamazaki"));

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }
    }

    @Nested
    @DisplayName("Controlled exactly-two legend rule exemption (Mothers Yamazaki)")
    class ControlledExactlyTwoExemption {

        private Card mothers() {
            Card card = createLegendaryCreature("Mothers Yamazaki");
            card.addStaticEffect(new IgnoreLegendRuleWhenExactlyTwoSameNameEffect(Subjects.permanentsYouControl()));
            return card;
        }

        @Test
        @DisplayName("Exactly two permanents with the name you control are exempt")
        void exactlyTwoControlledAreExempt() {
            addPermanent(player1Id, mothers());
            addPermanent(player1Id, mothers());
            addPermanent(player2Id, mothers());

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("A third permanent with the name you control counts even if it isn't legendary")
        void nonlegendaryThirdCopyCounts() {
            addPermanent(player1Id, mothers());
            addPermanent(player1Id, mothers());
            addPermanent(player1Id, createCreature("Mothers Yamazaki"));

            assertThat(svc.checkLegendRule(gd, player1Id)).isTrue();
        }
    }

    @Nested
    @DisplayName("Global legend rule exemption")
    class GlobalExemption {

        private Card globalExemption() {
            Card card = createCreature("Mirror Gallery");
            card.setType(CardType.ARTIFACT);
            card.addStaticEffect(new IgnoreLegendRuleEffect());
            return card;
        }

        @Test
        @DisplayName("A global exemption protects duplicate legends")
        void globalExemptionProtectsDuplicateLegends() {
            addPermanent(player2Id, globalExemption());
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }

        @Test
        @DisplayName("Removing the global exemption restores the legend rule")
        void removingGlobalExemptionRestoresLegendRule() {
            Permanent gallery = addPermanent(player1Id, globalExemption());
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            gd.playerBattlefields.get(player1Id).remove(gallery);

            assertThat(svc.checkLegendRule(gd, player1Id)).isTrue();
        }
    }

    @Nested
    @DisplayName("Player-scoped legend rule exemption for a duration (Hall of Echoes)")
    class PlayerScopedExemption {

        private void grantExemption(UUID playerId) {
            gd.floatingEffects.add(new FloatingContinuousEffect(UUID.randomUUID(), "Hall of Echoes", null, playerId,
                    new IgnoreLegendRuleEffect(Subjects.permanentsYouControl()), null, playerId, null,
                    Duration.UNTIL_END_OF_TURN, 0L));
        }

        @Test
        @DisplayName("Protects duplicate legends the exempted player controls")
        void protectsExemptedPlayersLegends() {
            grantExemption(player1Id);
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Doesn't protect another player's duplicate legends")
        void doesNotProtectOtherPlayersLegends() {
            grantExemption(player1Id);
            addPermanent(player2Id, createLegendaryCreature("Test Legend"));
            addPermanent(player2Id, createLegendaryCreature("Test Legend"));

            assertThat(svc.checkLegendRule(gd, player2Id)).isTrue();
        }
    }

    @Nested
    @DisplayName("Controlled creature legend rule exemption")
    class ControlledCreatureExemption {

        @Test
        @DisplayName("Protects duplicate legendary creatures")
        void protectsDuplicateLegendaryCreatures() {
            Card source = createCreature("Council of Reeds");
            source.addStaticEffect(new IgnoreLegendRuleEffect(Subjects.creaturesYouControl()));
            addPermanent(player1Id, source);
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }
    }

    @Nested
    @DisplayName("Controlled token legend rule exemption")
    class ControlledTokenExemption {

        @Test
        @DisplayName("Protects duplicate legendary tokens")
        void protectsDuplicateLegendaryTokens() {
            Card source = createCreature("Cadric, Soul Kindler");
            source.addStaticEffect(new IgnoreLegendRuleEffect(
                    Subjects.controlledBy(Subjects.you(), new PermanentIsTokenPredicate())));
            addPermanent(player1Id, source);

            Card firstToken = createLegendaryCreature("Test Legend");
            firstToken.setToken(true);
            Card secondToken = createLegendaryCreature("Test Legend");
            secondToken.setToken(true);
            addPermanent(player1Id, firstToken);
            addPermanent(player1Id, secondToken);

            assertThat(svc.checkLegendRule(gd, player1Id)).isFalse();
            verify(playerInputService, never()).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }
    }

    @Nested
    @DisplayName("Controlled creature-token legend rule exemption (The Master, Multiplied)")
    class ControlledCreatureTokenExemption {

        @Test
        @DisplayName("Legendary noncreature tokens are still subject to the legend rule")
        void noncreatureTokensAreNotExempt() {
            Card source = createCreature("The Master, Multiplied");
            source.addStaticEffect(new IgnoreLegendRuleEffect(Subjects.controlledBy(Subjects.you(),
                    new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                            new PermanentIsTokenPredicate())))));
            addPermanent(player1Id, source);
            Card firstToken = createLegendaryCreature("Test Relic");
            firstToken.setType(CardType.ARTIFACT);
            firstToken.setToken(true);
            Card secondToken = createLegendaryCreature("Test Relic");
            secondToken.setType(CardType.ARTIFACT);
            secondToken.setToken(true);
            addPermanent(player1Id, firstToken);
            addPermanent(player1Id, secondToken);
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class)))
                    .thenAnswer(invocation -> ((Permanent) invocation.getArgument(1)).getCard()
                            .hasType(CardType.CREATURE));

            assertThat(svc.checkLegendRule(gd, player1Id)).isTrue();
        }
    }

    @Nested
    @DisplayName("Legend rule violation detected")
    class ViolationDetected {

        @Test
        @DisplayName("Returns true and prompts choice when two legendary permanents share a name")
        void returnsTrueWithDuplicateLegendary() {
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            boolean result = svc.checkLegendRule(gd, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Opens the unfiltered game-rule permanent choice on violation")
        void callsPlayerInputServiceOnViolation() {
            Permanent perm1 = addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            Permanent perm2 = addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            svc.checkLegendRule(gd, player1Id);

            verify(playerInputService).beginRulePermanentChoice(
                    eq(gd),
                    eq(player1Id),
                    eq(List.of(perm1.getId(), perm2.getId())),
                    any(PermanentChoiceContext.LegendRule.class),
                    eq("You control multiple legendary permanents named Test Legend. Choose one to keep.")
            );
        }

        @Test
        @DisplayName("Sets LegendRule context with the correct card name")
        void setsLegendRuleContext() {
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            svc.checkLegendRule(gd, player1Id);

            assertThat(lastPermanentChoiceContext(playerInputService))
                    .isInstanceOf(PermanentChoiceContext.LegendRule.class);
            assertThat(((PermanentChoiceContext.LegendRule) lastPermanentChoiceContext(playerInputService)).cardName())
                    .isEqualTo("Test Legend");
        }

        @Test
        @DisplayName("Valid choice IDs contain both duplicate permanents")
        void validChoiceIdsContainBothPermanents() {
            Permanent perm1 = addPermanent(player1Id, createLegendaryCreature("Test Legend"));
            Permanent perm2 = addPermanent(player1Id, createLegendaryCreature("Test Legend"));

            svc.checkLegendRule(gd, player1Id);

            verify(playerInputService).beginRulePermanentChoice(
                    eq(gd),
                    eq(player1Id),
                    eq(List.of(perm1.getId(), perm2.getId())),
                    any(PermanentChoiceContext.LegendRule.class),
                    anyString()
            );
        }

        @Test
        @DisplayName("Only detects the first violation when multiple exist")
        void detectsFirstViolationOnly() {
            addPermanent(player1Id, createLegendaryCreature("Legend A"));
            addPermanent(player1Id, createLegendaryCreature("Legend A"));
            addPermanent(player1Id, createLegendaryCreature("Legend B"));
            addPermanent(player1Id, createLegendaryCreature("Legend B"));

            svc.checkLegendRule(gd, player1Id);

            assertThat(lastPermanentChoiceContext(playerInputService))
                    .isInstanceOf(PermanentChoiceContext.LegendRule.class);
            // Only one violation is processed at a time
            String choiceName = ((PermanentChoiceContext.LegendRule) lastPermanentChoiceContext(playerInputService)).cardName();
            assertThat(choiceName).isIn("Legend A", "Legend B");

            // PlayerInputService should be called exactly once (only first violation)
            verify(playerInputService).beginRulePermanentChoice(any(), any(), anyList(), any(), anyString());
        }
    }
}
