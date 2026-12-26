package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerChoosesOneEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TargetPlayerChoosesOneEffectHandlerTest {

    private static final ChooseOneEffect.ChooseOneOption DRAW_OPTION =
            new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1));
    private static final ChooseOneEffect.ChooseOneOption DRAW_TWO_OPTION =
            new ChooseOneEffect.ChooseOneOption("Draw two", new DrawCardEffect(2));

    @Mock private PlayerInputService playerInputService;
    @Mock private GameQueryService gameQueryService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private TargetPlayerChoosesOneEffectHandler handler;
    private GameData gd;
    private UUID controllerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        handler = new TargetPlayerChoosesOneEffectHandler(playerInputService, gameQueryService,
                subjectResolutionService);
        controllerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        for (UUID playerId : List.of(controllerId, opponentId)) {
            gd.orderedPlayerIds.add(playerId);
            gd.playerIds.add(playerId);
        }
    }

    private StackEntry resolving(CardEffect effect) {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), controllerId, "Source",
                new ArrayList<>(List.of(effect)));
        entry.setResolvingEffectIndex(0);
        return entry;
    }

    @Nested
    @DisplayName("Villainous choice faced by named players")
    class FacedBy {

        @Test
        @DisplayName("Puts one step after itself for each player it names, each faced by that player")
        void insertsAStepForEachFacingPlayer() {
            TargetPlayerChoosesOneEffect choice = TargetPlayerChoosesOneEffect.villainousChoiceFacedBy(
                    Subjects.eachPlayer(), List.of(DRAW_OPTION, DRAW_TWO_OPTION));
            StackEntry entry = resolving(choice);
            when(subjectResolutionService.players(gd, entry, choice, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));

            handler.resolve(gd, entry, choice);

            assertThat(entry.getEffectsToResolve()).containsExactly(choice,
                    choice.facedBy(controllerId), choice.facedBy(opponentId));
        }

        @Test
        @DisplayName("Reaching a player's step, how often they face it becomes that many steps")
        void insertsAStepForEachTime() {
            TargetPlayerChoosesOneEffect step = TargetPlayerChoosesOneEffect.villainousChoiceFacedBy(
                    Subjects.eachOpponent(), List.of(DRAW_OPTION, DRAW_TWO_OPTION)).facedBy(opponentId);
            StackEntry entry = resolving(step);
            when(gameQueryService.countAdditionalVillainousChoices(gd, opponentId)).thenReturn(2);

            handler.resolve(gd, entry, step);

            assertThat(entry.getEffectsToResolve()).containsExactly(step, step.facedBy(opponentId, 1, 3),
                    step.facedBy(opponentId, 2, 3), step.facedBy(opponentId, 3, 3));
            verifyNoInteractions(playerInputService);
        }

        @Test
        @DisplayName("One time's step records the facing player, asks them, and leaves the entry's target alone")
        void facingStepKeepsTheTarget() {
            UUID creatureId = UUID.randomUUID();
            TargetPlayerChoosesOneEffect step = TargetPlayerChoosesOneEffect.villainousChoiceFacedBy(
                    Subjects.eachOpponent(), List.of(DRAW_OPTION, DRAW_TWO_OPTION)).facedBy(opponentId, 2, 2);
            StackEntry entry = resolving(step);
            entry.setTargetId(creatureId);

            handler.resolve(gd, entry, step);

            assertThat(entry.getFacingPlayerId()).isEqualTo(opponentId);
            assertThat(entry.getTargetId()).isEqualTo(creatureId);
            assertThat(entry.getEffectsToResolve()).containsExactly(step);
            verify(playerInputService).beginVillainousChoice(gd, opponentId, entry.getCard(),
                    new ChooseOneEffect(List.of(DRAW_OPTION, DRAW_TWO_OPTION)), 2, 2);
        }

        @Test
        @DisplayName("The target player of a targeted villainous choice faces it")
        void targetFacesIt() {
            TargetPlayerChoosesOneEffect choice = TargetPlayerChoosesOneEffect.forTargetedPlayerVillainousChoice(
                    List.of(DRAW_OPTION, DRAW_TWO_OPTION));
            StackEntry entry = resolving(choice);
            entry.setTargetId(opponentId);

            handler.resolve(gd, entry, choice);

            assertThat(entry.getEffectsToResolve()).containsExactly(choice, choice.facedBy(opponentId, 1, 1));
        }

        @Test
        @DisplayName("A player who has left the game by their step isn't asked")
        void playerWhoLeftIsSkipped() {
            TargetPlayerChoosesOneEffect step = TargetPlayerChoosesOneEffect.villainousChoiceFacedBy(
                    Subjects.eachOpponent(), List.of(DRAW_OPTION, DRAW_TWO_OPTION)).facedBy(opponentId);
            StackEntry entry = resolving(step);
            gd.playerIds.remove(opponentId);

            handler.resolve(gd, entry, step);

            assertThat(entry.getEffectsToResolve()).containsExactly(step);
            verifyNoInteractions(playerInputService);
        }
    }

    @Test
    @DisplayName("Asking clears a re-run flag an earlier step left set, so the same choice isn't asked again")
    void askingClearsTheRerunFlag() {
        TargetPlayerChoosesOneEffect choice = new TargetPlayerChoosesOneEffect(List.of(DRAW_OPTION, DRAW_TWO_OPTION));
        gd.rerunCurrentEffectAfterInteraction = true;

        handler.resolve(gd, resolving(choice), choice);

        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
    }

    @Test
    @DisplayName("A targeted choice asks the entry's target player")
    void targetedChoiceAsksTheTarget() {
        TargetPlayerChoosesOneEffect choice = TargetPlayerChoosesOneEffect.forTargetedPlayer(
                List.of(DRAW_OPTION, DRAW_TWO_OPTION));
        StackEntry entry = resolving(choice);
        entry.setTargetId(opponentId);

        handler.resolve(gd, entry, choice);

        verify(playerInputService).beginChooseModeChoice(eq(gd), eq(opponentId), any(), any());
        assertThat(entry.getFacingPlayerId()).isNull();
    }
}
