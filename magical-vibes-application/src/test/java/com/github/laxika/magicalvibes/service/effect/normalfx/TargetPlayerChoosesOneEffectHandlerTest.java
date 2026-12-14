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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TargetPlayerChoosesOneEffectHandlerTest {

    private static final ChooseOneEffect.ChooseOneOption DRAW_OPTION =
            new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1));
    private static final ChooseOneEffect.ChooseOneOption DRAW_TWO_OPTION =
            new ChooseOneEffect.ChooseOneOption("Draw two", new DrawCardEffect(2));

    @Mock private PlayerInputService playerInputService;
    @Mock private VillainousChoiceSupport villainousChoiceSupport;
    @Mock private SubjectResolutionService subjectResolutionService;

    private TargetPlayerChoosesOneEffectHandler handler;
    private GameData gd;
    private UUID controllerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        handler = new TargetPlayerChoosesOneEffectHandler(playerInputService, villainousChoiceSupport,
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
        @DisplayName("A player's step records them as the facing player, asks them, and leaves the entry's target alone")
        void facingStepKeepsTheTarget() {
            UUID creatureId = UUID.randomUUID();
            TargetPlayerChoosesOneEffect step = TargetPlayerChoosesOneEffect.villainousChoiceFacedBy(
                    Subjects.eachOpponent(), List.of(DRAW_OPTION, DRAW_TWO_OPTION)).facedBy(opponentId);
            StackEntry entry = resolving(step);
            entry.setTargetId(creatureId);

            handler.resolve(gd, entry, step);

            assertThat(entry.getFacingPlayerId()).isEqualTo(opponentId);
            assertThat(entry.getTargetId()).isEqualTo(creatureId);
            verify(villainousChoiceSupport).beginChoice(eq(gd), eq(opponentId), any(), eq("Draw"),
                    eq(List.of("Draw", "Draw two")), anyString());
        }

        @Test
        @DisplayName("The chosen option's effects go right after the facing step")
        void chosenOptionIsSplicedIn() {
            TargetPlayerChoosesOneEffect step = TargetPlayerChoosesOneEffect.villainousChoiceFacedBy(
                    Subjects.eachOpponent(), List.of(DRAW_OPTION, DRAW_TWO_OPTION)).facedBy(opponentId);
            StackEntry entry = resolving(step);
            gd.villainousChoice.active = true;
            gd.villainousChoice.chosenMode = "Draw two";

            handler.resolve(gd, entry, step);

            assertThat(entry.getEffectsToResolve()).containsExactly(step, new DrawCardEffect(2));
            assertThat(gd.villainousChoice.active).isFalse();
        }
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
