package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedReturnDyingCreatureUnderControlEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterSourceControlLossSacrificeTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnDelayedGraveyardCardUnderControlEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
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

@ExtendWith(MockitoExtension.class)
class RegisterDelayedReturnDyingCreatureUnderControlEffectHandlerTest {

    @Mock
    private GameQueryService gameQueryService;
    @InjectMocks
    private RegisterDelayedReturnDyingCreatureUnderControlEffectHandler handler;

    private GameData gd;
    private UUID player1Id;
    private UUID sourcePermanentId;
    private UUID dyingCardId;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        sourcePermanentId = UUID.randomUUID();
        dyingCardId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
    }

    private List<CardEffect> delayedEffectsAfterResolving(RegisterDelayedReturnDyingCreatureUnderControlEffect effect) {
        Card source = new Card();
        source.setName("Source");
        StackEntry entry = TestStackDoor.triggered(source, player1Id, "Source", new ArrayList<>(List.of(effect)), 0,
                sourcePermanentId);
        entry.setTriggeringCard(dyingCardId, 3);

        handler.resolve(gd, entry, effect);

        assertThat(gd.temporaryGlobalTriggeredAbilities).hasSize(1);
        return gd.temporaryGlobalTriggeredAbilities.getFirst().ability().effects().stream()
                .map(EffectRegistration::effect).toList();
    }

    @Test
    @DisplayName("Seraph's delayed return is followed by the control-loss link of what it returned")
    void seraphReturnIsFollowedByTheControlLossLink() {
        List<CardEffect> effects = delayedEffectsAfterResolving(
                new RegisterDelayedReturnDyingCreatureUnderControlEffect());

        assertThat(effects).hasSize(2);
        assertThat(effects.getFirst()).isEqualTo(
                new ReturnDelayedGraveyardCardUnderControlEffect(player1Id, null, 0, null, null));
        assertThat(effects.get(1)).isEqualTo(
                new RegisterSourceControlLossSacrificeTriggerEffect(Subjects.returnedThisResolution()));
    }

    @Test
    @DisplayName("A return without the control-loss sacrifice has no link step")
    void returnWithoutSacrificeHasNoLinkStep() {
        List<CardEffect> effects = delayedEffectsAfterResolving(
                new RegisterDelayedReturnDyingCreatureUnderControlEffect(false, null, 0, null, null));

        assertThat(effects).containsExactly(
                new ReturnDelayedGraveyardCardUnderControlEffect(player1Id, null, 0, null, null));
    }
}
