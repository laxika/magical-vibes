package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.LinkCreatedTokensToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LinkCreatedTokensToSourceEffectHandlerTest {

    @Mock
    private SubjectResolutionService subjectResolutionService;
    @InjectMocks
    private LinkCreatedTokensToSourceEffectHandler handler;

    private GameData gd;
    private UUID player1Id;
    private UUID sourcePermanentId;
    private final LinkCreatedTokensToSourceEffect effect = new LinkCreatedTokensToSourceEffect();

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        sourcePermanentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
    }

    private StackEntry entry(UUID sourceId) {
        Card source = new Card();
        source.setName("Source");
        return TestStackDoor.triggered(source, player1Id, "Source", new ArrayList<>(List.of(effect)), 0, sourceId);
    }

    @Test
    @DisplayName("Records the tokens the subject names as created with the source, beside the ones already recorded")
    void recordsTokensAsCreatedWithSource() {
        UUID earlierId = UUID.randomUUID();
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        gd.sourceCreatedTokens.put(sourcePermanentId, new HashSet<>(Set.of(earlierId)));
        StackEntry entry = entry(sourcePermanentId);
        when(subjectResolutionService.permanentIds(gd, entry, effect, Subjects.createdThisResolution()))
                .thenReturn(List.of(firstId, secondId));

        handler.resolve(gd, entry, effect);

        assertThat(gd.sourceCreatedTokens.get(sourcePermanentId)).containsExactlyInAnyOrder(earlierId, firstId,
                secondId);
    }

    @Test
    @DisplayName("Records nothing when the subject names no token")
    void recordsNothingForNoToken() {
        StackEntry entry = entry(sourcePermanentId);
        when(subjectResolutionService.permanentIds(gd, entry, effect, Subjects.createdThisResolution()))
                .thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        assertThat(gd.sourceCreatedTokens).isEmpty();
    }

    @Test
    @DisplayName("Records nothing for an ability with no source permanent")
    void recordsNothingWithoutSourcePermanent() {
        StackEntry entry = entry(null);

        handler.resolve(gd, entry, effect);

        assertThat(gd.sourceCreatedTokens).isEmpty();
        verify(subjectResolutionService, never()).permanentIds(any(), any(), any(), any());
    }
}
