package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("MutationSupport")
class MutationSupportTest {

    private final GameQueryService gameQueryService = mock(GameQueryService.class);
    private final MutationSupport support = new MutationSupport(gameQueryService, mock(TargetLegalityService.class),
            mock(InteractionHandlerRegistry.class), mock(GameLogService.class));
    private final UUID playerId = UUID.randomUUID();
    private final GameData gameData = new GameData(UUID.randomUUID(), "mutate", playerId, "Player");

    @Nested
    @DisplayName("Whether a resolving mutation can merge")
    class CanMerge {

        @Test
        @DisplayName("It can while the creature it mutates onto is on the battlefield")
        void canMergeOntoPresentCreature() {
            Permanent host = new Permanent(new Card());
            StackEntry entry = mutatingOnto(host.getId());
            when(gameQueryService.findPermanentById(gameData, host.getId())).thenReturn(host);

            assertThat(support.canMerge(gameData, entry)).isTrue();
        }

        @Test
        @DisplayName("It can't once that creature has left the battlefield")
        void cannotMergeOntoGoneCreature() {
            StackEntry entry = mutatingOnto(UUID.randomUUID());

            assertThat(support.canMerge(gameData, entry)).isFalse();
        }
    }

    @Nested
    @DisplayName("What a merge gives the permanent")
    class Merge {

        @Test
        @DisplayName("A flip card in it keeps its flipped half, with the mutating card's abilities (CR 731.2h)")
        void keepsFlippedHalf() {
            Card front = named("Front");
            front.setFlippedHalf(named("Flipped"));
            Permanent host = new Permanent(front);
            StackEntry entry = mutatingOnto(host.getId());
            when(gameQueryService.findPermanentById(gameData, host.getId())).thenReturn(host);

            support.merge(gameData, entry, false);

            assertThat(host.getCard().getName()).isEqualTo("Front");
            host.setFlipped(true);
            assertThat(host.getCard().getName()).isEqualTo("Flipped");
        }

        private Card named(String name) {
            Card card = new Card();
            card.setName(name);
            return card;
        }
    }

    private StackEntry mutatingOnto(UUID targetId) {
        return new StackEntry(StackEntryType.CREATURE_SPELL, new Card(), playerId, "Mutating spell", List.of(),
                targetId, (UUID) null);
    }
}
