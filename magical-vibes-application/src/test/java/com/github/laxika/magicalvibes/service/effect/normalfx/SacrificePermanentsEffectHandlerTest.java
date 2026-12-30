package com.github.laxika.magicalvibes.service.effect.normalfx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Which steps {@link SacrificePermanentsEffectHandler} puts next. What those steps do is covered by the card tests
 * (Cruel Edict, Barter in Blood, Storm Fleet Arsonist, Yawning Fissure, Destructive Force, The Eldest Reborn).
 */
@ExtendWith(MockitoExtension.class)
class SacrificePermanentsEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private AmountEvaluationService amountEvaluationService;

    private SacrificePermanentsEffectHandler handler;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.addAll(List.of(player1Id, player2Id));
        gd.playerIds.addAll(List.of(player1Id, player2Id));
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        handler = new SacrificePermanentsEffectHandler(gameLogService, gameQueryService, predicateEvaluationService,
                amountEvaluationService, new SubjectResolutionService(gameQueryService, predicateEvaluationService,
                        mock(TargetLegalityService.class)));
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.canEffectCauseSacrifice(any(), any(), any())).thenReturn(true);
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                any(PermanentPredicate.class), any(FilterContext.class))).thenAnswer(invocation -> {
                    Permanent permanent = invocation.getArgument(0);
                    return switch (invocation.<PermanentPredicate>getArgument(1)) {
                        case PermanentIsCreaturePredicate ignored -> permanent.getCard().getType() == CardType.CREATURE;
                        case PermanentIsLandPredicate ignored -> permanent.getCard().getType() == CardType.LAND;
                        default -> true;
                    };
                });
        stubCount(1);
    }

    private Card createCard(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    private Permanent addPermanent(UUID playerId, String name, CardType type) {
        Permanent permanent = new Permanent(createCard(name, type));
        gd.playerBattlefields.get(playerId).add(permanent);
        return permanent;
    }

    private void stubCount(int count) {
        lenient().when(amountEvaluationService.evaluate(any(GameData.class), any(DynamicAmount.class),
                any(AmountContext.class))).thenReturn(count);
    }

    private SacrificePermanentsEffect creatures(int count, PlayerSubject player) {
        return new SacrificePermanentsEffect(count, new PermanentIsCreaturePredicate(), player);
    }

    /** The entry whose first step {@code effect} is, as the resolution loop hands it to the handler. */
    private StackEntry resolve(UUID targetId, CardEffect effect) {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Source", CardType.SORCERY),
                player1Id, "Source", List.of(effect), 0, targetId, null);
        gd.resolvingEntry = entry;
        entry.setResolvingEffectIndex(0);
        handler.resolve(gd, entry, effect);
        return entry;
    }

    private static List<CardEffect> stepsAfter(StackEntry entry) {
        List<CardEffect> steps = entry.getEffectsToResolve();
        return steps.subList(1, steps.size());
    }

    private static PermanentSubject these(Permanent... permanents) {
        return Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAnyOfPredicate(Stream.of(permanents)
                .<PermanentPredicate>map(p -> new PermanentIsSpecificPermanentPredicate(p.getId())).toList()));
    }

    @Test
    @DisplayName("A player with no more than they must sacrifice isn't asked: all of it is sacrificed in one step")
    void noChoiceSacrificesAllAtOnce() {
        Permanent first = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
        Permanent second = addPermanent(player2Id, "Giant Spider", CardType.CREATURE);
        addPermanent(player2Id, "Forest", CardType.LAND);
        stubCount(2);

        StackEntry entry = resolve(player2Id, creatures(2, Subjects.targetPlayer()));

        assertThat(stepsAfter(entry)).containsExactly(
                new SacrificeSelfEffect(these(first, second), Subjects.eachPlayer()));
    }

    @Test
    @DisplayName("A player with more to choose from chooses in one step and the next step sacrifices what was chosen")
    void choiceThenSacrifice() {
        Permanent first = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
        Permanent second = addPermanent(player2Id, "Giant Spider", CardType.CREATURE);

        StackEntry entry = resolve(player2Id, creatures(1, Subjects.targetPlayer()));

        assertThat(stepsAfter(entry)).containsExactly(
                ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 1, these(first, second), "a creature")
                        .toSacrifice(),
                new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.eachPlayer()));
    }

    @Test
    @DisplayName("When one of several players has a choice, everyone's permanents are offered before the one sacrifice")
    void everyPlayersPermanentsAreInTheOneChoice() {
        Permanent mine = addPermanent(player1Id, "Grizzly Bears", CardType.CREATURE);
        Permanent first = addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
        Permanent second = addPermanent(player2Id, "Giant Spider", CardType.CREATURE);

        StackEntry entry = resolve(null, creatures(1, Subjects.eachPlayer()));

        assertThat(stepsAfter(entry)).hasSize(2).first().isEqualTo(ChoosePermanentsEffect.eachChooses(
                Subjects.eachPlayer(), 1, these(mine, first, second), "a creature").toSacrifice());
    }

    @Test
    @DisplayName("A count of its own for each player is counted again for the player who chooses")
    void countPerPlayerIsCountedForEachChooser() {
        addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
        addPermanent(player2Id, "Giant Spider", CardType.CREATURE);

        StackEntry entry = resolve(null, new SacrificePermanentsEffect(new Fixed(1),
                new PermanentIsCreaturePredicate(), Subjects.eachPlayer(), true));

        assertThat(((ChoosePermanentsEffect) stepsAfter(entry).getFirst()).eachChoice().countedForEach()).isTrue();
    }

    @Test
    @DisplayName("\"Any number\" always asks, even about a lone permanent, and allows none")
    void anyNumberAsksAboutALoneMatch() {
        Permanent forest = addPermanent(player1Id, "Forest", CardType.LAND);
        stubCount(Integer.MAX_VALUE);

        StackEntry entry = resolve(null,
                SacrificePermanentsEffect.anyNumber(new PermanentIsLandPredicate(), Subjects.you()));

        assertThat(stepsAfter(entry)).hasSize(2).first().isEqualTo(ChoosePermanentsEffect.eachChoosesUpTo(
                Subjects.eachPlayer(), Integer.MAX_VALUE, these(forest), "any number of permanents").toSacrifice());
    }

    @Test
    @DisplayName("\"Any number\" is one player's choice: an each-player subject is refused")
    void anyNumberRefusesEachPlayer() {
        assertThatThrownBy(() -> SacrificePermanentsEffect.anyNumber(new PermanentIsLandPredicate(),
                Subjects.eachPlayer())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A player with nothing matching is named in the log and the step records nothing sacrificed")
    void nothingToSacrifice() {
        addPermanent(player2Id, "Forest", CardType.LAND);

        StackEntry entry = resolve(null, creatures(1, Subjects.eachOpponent()));

        assertThat(stepsAfter(entry)).isEmpty();
        assertThat(entry.getResolutionResults().outcomes()).containsKey(StepKind.SACRIFICE);
        assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).happened()).isFalse();
        verify(gameLogService).append(gd, GameLog.text("Player2 has no creatures to sacrifice."));
        verify(gameLogService, never()).append(gd, GameLog.text("Player1 has no creatures to sacrifice."));
    }

    @Test
    @DisplayName("A count of zero sacrifices nothing and asks nobody")
    void zeroCountIsNoOp() {
        addPermanent(player2Id, "Forest", CardType.LAND);
        stubCount(0);

        assertThat(stepsAfter(resolve(player2Id, new SacrificePermanentsEffect(1, new PermanentIsLandPredicate(),
                Subjects.targetPlayer())))).isEmpty();
    }

    @Test
    @DisplayName("Without a target player nothing happens")
    void noTargetPlayer() {
        assertThat(stepsAfter(resolve(null, creatures(1, Subjects.targetPlayer())))).isEmpty();
        verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
    }

    @Test
    @DisplayName("A player the opponent's effect can't make sacrifice is skipped without a word")
    void protectedPlayerDoesNotSacrifice() {
        addPermanent(player2Id, "Grizzly Bears", CardType.CREATURE);
        when(gameQueryService.canEffectCauseSacrifice(gd, player2Id, player1Id)).thenReturn(false);

        StackEntry entry = resolve(player2Id, creatures(1, Subjects.targetPlayer()));

        assertThat(stepsAfter(entry)).isEmpty();
        assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).happened()).isFalse();
        verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
    }

    @Test
    @DisplayName("When the target is a planeswalker, its controller sacrifices")
    void targetedPlaneswalkersControllerSacrifices() {
        UUID planeswalkerId = UUID.randomUUID();
        when(gameQueryService.findPermanentController(gd, planeswalkerId)).thenReturn(player2Id);
        Permanent forest = addPermanent(player2Id, "Forest", CardType.LAND);

        StackEntry entry = resolve(planeswalkerId, new SacrificePermanentsEffect(1, new PermanentTruePredicate(),
                Subjects.allOf(Subjects.targetPlayerDeclaredElsewhere(), Subjects.controllerOf(Subjects.target()))));

        assertThat(stepsAfter(entry)).containsExactly(
                new SacrificeSelfEffect(these(forest), Subjects.eachPlayer()));
    }

    @Test
    @DisplayName("Without handed target cards, the filter reads the entry's target permanent as the target card")
    void filterReadsTheEntrysTargetPermanentAsTheTargetCard() {
        Permanent target = addPermanent(player1Id, "Targeted creature", CardType.CREATURE);
        when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);

        resolve(target.getId(), creatures(1, Subjects.you()));

        verify(predicateEvaluationService, atLeastOnce()).matchesPermanentPredicate(any(Permanent.class),
                any(PermanentPredicate.class),
                argThat(context -> target.getOriginalCard().getId().equals(context.targetCardId())));
    }

    @Test
    @DisplayName("Refuses to resolve for an entry that isn't the one resolving, whose next steps nobody would run")
    void refusesAnEntryThatIsNotResolving() {
        addPermanent(player1Id, "Grizzly Bears", CardType.CREATURE);
        SacrificePermanentsEffect effect = creatures(1, Subjects.you());
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, createCard("Source", CardType.SORCERY),
                player1Id, "Source", List.of(effect), 0, null, null);

        assertThatThrownBy(() -> handler.resolve(gd, entry, effect)).isInstanceOf(IllegalStateException.class);
    }
}
