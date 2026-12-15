package com.github.laxika.magicalvibes.service.effect.normalfx;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.DiscardCardUnlessAttackedThisTurnEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DiscardCardUnlessAttackedThisTurnEffectHandlerTest extends AbstractPlayerInteractionHandlerTest {

    @Test
            @DisplayName("Skips discard when player attacked this turn")
            void skipsDiscardWhenAttacked() {
                Card card = createCard("Keldon Marauders");
                DiscardCardUnlessAttackedThisTurnEffect effect = new DiscardCardUnlessAttackedThisTurnEffect();
                StackEntry entry = createEntry(card, player1Id, List.of(effect));
                CombatHistoryFixtures.attacked(gd, player1Id);

                resolveEffect(gd, entry, new DiscardCardUnlessAttackedThisTurnEffect());

                verify(playerInputService, never()).beginDiscardChoice(any(), any(), anyInt());
                verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                        logEntry.plainText().contains("attacked this turn")));
            }

            @Test
            @DisplayName("Forces discard when player did not attack")
            void forcesDiscardWhenDidNotAttack() {
                Card card = createCard("Keldon Marauders");
                DiscardCardUnlessAttackedThisTurnEffect effect = new DiscardCardUnlessAttackedThisTurnEffect();
                StackEntry entry = createEntry(card, player1Id, List.of(effect));
                gd.playerHands.get(player1Id).add(createCard("Mountain"));

                resolveEffect(gd, entry, new DiscardCardUnlessAttackedThisTurnEffect());

                assertThat(gd.discardCausedByOpponent).isFalse();
                verify(playerInputService).beginDiscardChoice(eq(gd), eq(player1Id), anyInt(),
                        any(DiscardFollowUp.class));
            }
}
