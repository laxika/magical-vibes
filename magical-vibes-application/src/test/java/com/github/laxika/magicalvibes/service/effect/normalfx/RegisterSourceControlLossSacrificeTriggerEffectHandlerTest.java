package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.RegisterSourceControlLossSacrificeTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterSourceControlLossSacrificeTriggerEffectHandlerTest {

    private static final RegisterSourceControlLossSacrificeTriggerEffect EFFECT =
            new RegisterSourceControlLossSacrificeTriggerEffect(Subjects.returnedThisResolution());

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private SubjectResolutionService subjectResolutionService;
    @InjectMocks
    private RegisterSourceControlLossSacrificeTriggerEffectHandler handler;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private Permanent source;
    private Permanent returned;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        Card sourceCard = new Card();
        sourceCard.setName("Source");
        source = new Permanent(sourceCard);
        Card returnedCard = new Card();
        returnedCard.setName("Returned");
        returned = new Permanent(returnedCard);
        entry = TestStackDoor.triggered(sourceCard, player1Id, "Source", new ArrayList<>(List.of(EFFECT)), 0,
                source.getId());
    }

    @Test
    @DisplayName("Links the returned permanents to the source, watched from its controller")
    void linksReturnedPermanentsToTheSource() {
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
        when(gameQueryService.findPermanentController(gd, source.getId())).thenReturn(player1Id);
        when(subjectResolutionService.permanents(gd, entry, EFFECT, EFFECT.subject())).thenReturn(List.of(returned));

        handler.resolve(gd, entry, EFFECT);

        assertThat(gd.seraphReturnedCreatures.get(source.getId())).containsExactly(returned.getId());
        assertThat(gd.seraphControlWatch.get(source.getId())).isEqualTo(player1Id);
        assertThat(gd.seraphLinkedController.get(source.getId())).isEqualTo(player1Id);
    }

    @Test
    @DisplayName("When another player controls the source, the watch starts from that player, not the ability's controller")
    void watchStartsFromTheSourcesCurrentController() {
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
        when(gameQueryService.findPermanentController(gd, source.getId())).thenReturn(player2Id);
        when(subjectResolutionService.permanents(gd, entry, EFFECT, EFFECT.subject())).thenReturn(List.of(returned));

        handler.resolve(gd, entry, EFFECT);

        assertThat(gd.seraphControlWatch.get(source.getId())).isEqualTo(player2Id);
        assertThat(gd.seraphLinkedController.get(source.getId())).isEqualTo(player1Id);
    }

    @Test
    @DisplayName("Nothing is linked once the source has left the battlefield")
    void nothingLinkedWhenTheSourceIsGone() {
        handler.resolve(gd, entry, EFFECT);

        assertThat(gd.seraphReturnedCreatures).isEmpty();
        assertThat(gd.seraphControlWatch).isEmpty();
    }

    @Test
    @DisplayName("Nothing is linked when nothing was returned")
    void nothingLinkedWhenNothingReturned() {
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
        when(subjectResolutionService.permanents(gd, entry, EFFECT, EFFECT.subject())).thenReturn(List.of());

        handler.resolve(gd, entry, EFFECT);

        assertThat(gd.seraphReturnedCreatures).isEmpty();
        assertThat(gd.seraphControlWatch).isEmpty();
    }
}
