package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrantActivatedAbilityEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private GrantActivatedAbilityEffectHandler handler;
    private GameData gd;
    private UUID controllerId;
    private final Permanent creature = permanent("Grizzly Bears");

    @BeforeEach
    void setUp() {
        handler = new GrantActivatedAbilityEffectHandler(gameQueryService, gameLogService, subjectResolutionService);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
    }

    private static Permanent permanent(String name) {
        Card card = new Card();
        card.setName(name);
        return new Permanent(card);
    }

    private static ActivatedAbility onlyItsGrantingPlayer() {
        return new ActivatedAbility(false, "{1}", List.of(new GainLifeEffect(1)), "{1}: You gain 1 life.")
                .withActivatableOnlyByGrantingPlayer();
    }

    private StackEntry resolve(GrantActivatedAbilityEffect grant) {
        Card source = new Card();
        source.setName("Granter");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, controllerId, "spell",
                List.of(grant));
        when(subjectResolutionService.permanents(eq(gd), eq(entry), eq(grant), eq(Subjects.target())))
                .thenReturn(List.of(creature));
        return entry;
    }

    private ActivatedAbility grantedAbility() {
        List<FloatingContinuousEffect> grants = gd.floatingEffects.stream()
                .filter(floating -> creature.getId().equals(floating.affectedPermanentId()))
                .toList();
        assertThat(grants).hasSize(1);
        return ((GrantActivatedAbilityEffect) grants.getFirst().effect()).ability();
    }

    @Nested
    @DisplayName("The player the grant binds")
    class GrantedFor {

        @Test
        @DisplayName("Binds the grant's controller as the granting player by default")
        void bindsControllerByDefault() {
            GrantActivatedAbilityEffect grant = new GrantActivatedAbilityEffect(onlyItsGrantingPlayer(),
                    Subjects.target(), null, Duration.PERMANENT);
            StackEntry entry = resolve(grant);

            handler.resolve(gd, entry, grant);

            assertThat(grantedAbility().getGrantingPlayerId()).isEqualTo(controllerId);
        }

        @Test
        @DisplayName("Binds the player grantedFor names as the grant resolves, so only they may activate it")
        void bindsNamedPlayer() {
            UUID opponentId = UUID.randomUUID();
            PlayerSubject targetsController = Subjects.controllerOf(Subjects.target());
            GrantActivatedAbilityEffect grant = new GrantActivatedAbilityEffect(onlyItsGrantingPlayer(),
                    Subjects.target(), null, Duration.PERMANENT).grantedFor(targetsController);
            StackEntry entry = resolve(grant);
            when(subjectResolutionService.player(eq(gd), eq(entry), any(), eq(targetsController)))
                    .thenReturn(opponentId);

            handler.resolve(gd, entry, grant);

            ActivatedAbility granted = grantedAbility();
            assertThat(granted.getGrantingPlayerId()).isEqualTo(opponentId);
            assertThat(granted.activatorRestrictionViolation(controllerId, controllerId, controllerId, null))
                    .isNotNull();
            assertThat(granted.activatorRestrictionViolation(opponentId, controllerId, controllerId, null)).isNull();
        }
    }
}
