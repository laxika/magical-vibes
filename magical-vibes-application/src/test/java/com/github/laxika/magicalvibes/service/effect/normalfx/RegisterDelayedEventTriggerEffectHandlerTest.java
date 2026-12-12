package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEventTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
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
class RegisterDelayedEventTriggerEffectHandlerTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private SubjectResolutionService subjectResolutionService;
    @InjectMocks
    private RegisterDelayedEventTriggerEffectHandler handler;

    private GameData gd;
    private UUID player1Id;
    private UUID sourcePermanentId;
    private UUID firstTokenId;
    private UUID secondTokenId;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        sourcePermanentId = UUID.randomUUID();
        firstTokenId = UUID.randomUUID();
        secondTokenId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
    }

    private StackEntry resolve(RegisterDelayedEventTriggerEffect effect, List<UUID> named) {
        Card source = new Card();
        source.setName("Source");
        StackEntry entry = TestStackDoor.triggered(source, player1Id, "Source", new ArrayList<>(List.of(effect)), 0,
                sourcePermanentId);
        when(subjectResolutionService.permanentIds(gd, entry, effect, Subjects.createdThisResolution()))
                .thenReturn(named);
        handler.resolve(gd, entry, effect);
        return entry;
    }

    @Test
    @DisplayName("\"When that token leaves the battlefield\" makes one ability about each permanent named")
    void permanentLeavesMakesOneAbilityPerPermanent() {
        resolve(RegisterDelayedEventTriggerEffect.whenLeaves(Subjects.createdThisResolution(),
                new SacrificeSelfEffect()), List.of(firstTokenId, secondTokenId));

        assertThat(gd.temporaryGlobalTriggeredAbilities)
                .extracting(TemporaryGlobalTriggeredAbility::watchedPermanentId)
                .containsExactly(firstTokenId, secondTokenId);
        assertThat(gd.temporaryGlobalTriggeredAbilities)
                .allSatisfy(delayed -> {
                    assertThat(delayed.sourcePermanentId()).isEqualTo(sourcePermanentId);
                    assertThat(delayed.controllerId()).isEqualTo(player1Id);
                });
    }

    @Test
    @DisplayName("\"When that token leaves the battlefield\" makes none when nothing is named")
    void permanentLeavesMakesNoneForNothingNamed() {
        resolve(RegisterDelayedEventTriggerEffect.whenLeaves(Subjects.createdThisResolution(),
                new SacrificeSelfEffect()), List.of());

        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("\"Exile those tokens when this leaves\" is one ability about the source and every permanent named")
    void sourceLeavesIsAboutEveryPermanentNamed() {
        when(gameQueryService.findPermanentById(gd, sourcePermanentId)).thenReturn(new Permanent(new Card()));

        resolve(RegisterDelayedEventTriggerEffect.aboutWhenSourceLeaves(Subjects.createdThisResolution(),
                new ExileTargetPermanentEffect(Subjects.triggeringAll())), List.of(firstTokenId, secondTokenId));

        assertThat(gd.temporaryGlobalTriggeredAbilities).hasSize(1);
        TemporaryGlobalTriggeredAbility delayed = gd.temporaryGlobalTriggeredAbilities.getFirst();
        assertThat(delayed.watchedPermanentId()).isEqualTo(sourcePermanentId);
        assertThat(delayed.referents().permanentIds()).containsExactly(firstTokenId, secondTokenId);
        assertThat(delayed.referents().triggeringPermanentId()).isEqualTo(firstTokenId);
    }

    @Test
    @DisplayName("\"Exile those tokens when this leaves\" makes none once the source has left the battlefield")
    void sourceLeavesMakesNoneOnceSourceLeft() {
        Card source = new Card();
        source.setName("Source");
        var effect = RegisterDelayedEventTriggerEffect.aboutWhenSourceLeaves(Subjects.createdThisResolution(),
                new ExileTargetPermanentEffect(Subjects.triggeringAll()));
        StackEntry entry = TestStackDoor.triggered(source, player1Id, "Source", new ArrayList<>(List.of(effect)), 0,
                sourcePermanentId);
        when(gameQueryService.findPermanentById(gd, sourcePermanentId)).thenReturn(null);

        handler.resolve(gd, entry, effect);

        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }
}
