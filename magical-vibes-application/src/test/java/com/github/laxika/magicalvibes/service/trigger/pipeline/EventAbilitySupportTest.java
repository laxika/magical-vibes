package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventAbilitySupportTest {

    @Mock
    private TriggerIndex triggerIndex;
    @Mock
    private GameQueryService gameQueryService;

    private EventAbilitySupport sut;
    private GameData gd;
    private Permanent first;
    private Permanent second;

    @BeforeEach
    void setUp() {
        UUID player1Id = UUID.randomUUID();
        UUID player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIds.addAll(List.of(player1Id, player2Id));
        gd.orderedPlayerIds.addAll(List.of(player1Id, player2Id));
        first = new Permanent(new Card());
        second = new Permanent(new Card());
        gd.playerBattlefields.put(player1Id, new ArrayList<>(List.of(first)));
        gd.playerBattlefields.put(player2Id, new ArrayList<>(List.of(second)));
        when(gameQueryService.withQueryScope(eq(gd), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        when(triggerIndex.permanentAbilities(eq(gd), any())).thenReturn(List.of());
        sut = new EventAbilitySupport(triggerIndex, null, null, null, gameQueryService);
    }

    @Test
    @DisplayName("An ability granted to any player's permanent counts as watching the event")
    void grantedAbilityOfAnyPermanentWatches() {
        when(triggerIndex.permanentAbilities(gd, second)).thenReturn(List.of(
                new TriggeredAbility(Triggers.playerTapsLandForMana(), new DrawCardEffect(1))));

        assertThat(sut.anyPermanentWatches(gd, Triggers.playerTapsLandForMana())).isTrue();
    }

    @Test
    @DisplayName("Without an ability for the event nothing watches it, found out in one query scope")
    void abilityForAnotherEventDoesNotWatch() {
        when(triggerIndex.permanentAbilities(gd, second)).thenReturn(List.of(
                new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(), new DrawCardEffect(1))));

        assertThat(sut.anyPermanentWatches(gd, Triggers.playerTapsLandForMana())).isFalse();

        verify(gameQueryService, times(1)).withQueryScope(eq(gd), any());
        verify(triggerIndex).permanentAbilities(gd, first);
    }
}
