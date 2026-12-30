package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MandatoryLoopServiceTest {

    private static final UUID PLAYER = UUID.randomUUID();

    @Mock private GameOutcomeService gameOutcomeService;

    private MandatoryLoopService service;
    private GameData gd;

    @BeforeEach
    void setUp() {
        service = new MandatoryLoopService(gameOutcomeService);
        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER, "Player");
        gd.orderedPlayerIds.add(PLAYER);
        gd.playerLifeTotals.put(PLAYER, 2000);
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        push();
    }

    @Test
    @DisplayName("Declares a draw once enough abilities have each led to the next")
    void longChainIsADraw() {
        assertThat(resolveChain(MandatoryLoopService.LOOP_DEPTH - 1)).isFalse();
        verify(gameOutcomeService, never()).declareDraw(any());

        assertThat(resolveChain(1)).isTrue();
        verify(gameOutcomeService).declareDraw(gd);
    }

    @Test
    @DisplayName("Finds the loop above other abilities and while the stack grows")
    void growingStackIsADraw() {
        boolean ended = false;
        for (int i = 0; i < MandatoryLoopService.LOOP_DEPTH; i++) {
            ended = resolveTop();
            push();
            push();
        }

        assertThat(ended).isTrue();
    }

    @Test
    @DisplayName("Many abilities triggered by one event are no loop")
    void burstIsNoLoop() {
        resolveTop();
        for (int i = 0; i < 3 * MandatoryLoopService.LOOP_DEPTH; i++) {
            push();
        }
        while (!gd.stack.isEmpty()) {
            assertThat(resolveTop()).isFalse();
        }

        verify(gameOutcomeService, never()).declareDraw(any());
    }

    @Test
    @DisplayName("A chain that costs life is no loop while it does, and one when it stops")
    void usingLifeUpPostponesTheDraw() {
        gd.playerLifeTotals.put(PLAYER, 1000);
        for (int i = 0; i < 700; i++) {
            gd.playerLifeTotals.merge(PLAYER, -1, Integer::sum);
            assertThat(resolveChain(1)).isFalse();
        }

        assertThat(resolveChain(2 * MandatoryLoopService.LOOP_DEPTH)).isTrue();
    }

    @Test
    @DisplayName("A player at 0 life who can't lose gets no closer to losing, so the loop is a draw")
    void lifeBelowZeroIsNotUsedUp() {
        gd.playerLifeTotals.put(PLAYER, 0);
        boolean ended = false;
        for (int i = 0; i < MandatoryLoopService.LOOP_DEPTH; i++) {
            gd.playerLifeTotals.merge(PLAYER, -1, Integer::sum);
            ended = resolveChain(1);
        }

        assertThat(ended).isTrue();
    }

    @Test
    @DisplayName("A new step starts the count again")
    void newStepStartsAgain() {
        resolveChain(MandatoryLoopService.LOOP_DEPTH - 1);
        gd.stack.clear();
        gd.currentStep = TurnStep.END_STEP;
        push();

        assertThat(resolveChain(MandatoryLoopService.LOOP_DEPTH - 1)).isFalse();
    }

    @Test
    @DisplayName("A player's own action starts the count again")
    void playerActionStartsAgain() {
        resolveChain(MandatoryLoopService.LOOP_DEPTH - 1);
        gd.restartMandatoryLoopWatch();

        assertThat(resolveChain(MandatoryLoopService.LOOP_DEPTH - 1)).isFalse();
    }

    /** Resolves up to {@code count} abilities, each putting the next on the stack; whether the game ended. */
    private boolean resolveChain(int count) {
        for (int i = 0; i < count; i++) {
            if (resolveTop()) {
                return true;
            }
            push();
        }
        return false;
    }

    private boolean resolveTop() {
        StackEntry entry = gd.stack.getLast();
        boolean ended = service.endsInDraw(gd, entry);
        gd.stack.remove(entry);
        return ended;
    }

    private void push() {
        Card card = new Card();
        card.setName("Source");
        gd.stack.add(new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, PLAYER, "ability", List.of()));
    }
}
