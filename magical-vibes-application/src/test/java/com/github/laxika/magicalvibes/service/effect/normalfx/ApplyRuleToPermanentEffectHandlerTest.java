package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayersPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplyRuleToPermanentEffectHandlerTest {

    @Mock
    private SubjectResolutionService subjectResolutionService;
    @Mock
    private GameLogService gameLogService;

    private ApplyRuleToPermanentEffectHandler handler;
    private GameData gd;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        handler = new ApplyRuleToPermanentEffectHandler(subjectResolutionService, gameLogService);
    }

    @Test
    @DisplayName("The rule floats as it is on each permanent the subject names, for the stated duration")
    void floatsTheRuleOnEachPermanent() {
        var apply = ApplyRuleToPermanentEffect.untilEndOfCombat(new MustAttackEffect(), Subjects.target());
        StackEntry entry = entry(apply);
        Permanent first = permanent();
        Permanent second = permanent();
        when(subjectResolutionService.permanents(gd, entry, apply, Subjects.target()))
                .thenReturn(List.of(first, second));

        handler.resolve(gd, entry, apply);

        for (Permanent permanent : List.of(first, second)) {
            assertThat(gd.floatingEffectsOnPermanent(permanent.getId(), MustAttackEffect.class)).singleElement()
                    .satisfies(rule -> {
                        assertThat(rule.effect()).isEqualTo(new MustAttackEffect());
                        assertThat(rule.duration()).isEqualTo(Duration.UNTIL_END_OF_COMBAT);
                        assertThat(rule.controllerId()).isEqualTo(playerId);
                    });
        }
        verify(gameLogService, times(2)).append(any(), any());
    }

    @Test
    @DisplayName("A rule whose permanent has left the battlefield floats nothing")
    void floatsNothingWithoutAPermanent() {
        var apply = ApplyRuleToPermanentEffect.untilEndOfTurn(new GrantAdditionalBlockEffect(1), Subjects.source());
        StackEntry entry = entry(apply);
        when(subjectResolutionService.permanents(gd, entry, apply, Subjects.source())).thenReturn(List.of());

        handler.resolve(gd, entry, apply);

        assertThat(gd.floatingEffectsOfTypes(GrantAdditionalBlockEffect.class)).isEmpty();
        verify(gameLogService, never()).append(any(), any());
    }

    @Test
    @DisplayName("A value this resolution chose is written into the rule's filter as it begins")
    void bindsWhatTheResolutionChose() {
        var printed = new PermanentControlledByPlayersPredicate(Subjects.eachOpponent());
        var bound = new PermanentControlledByPlayerPredicate(playerId);
        var apply = ApplyRuleToPermanentEffect.untilEndOfTurn(
                new CanBeBlockedOnlyByFilterEffect(printed, "those creatures"), Subjects.target());
        StackEntry entry = entry(apply);
        Permanent creature = permanent();
        when(subjectResolutionService.permanents(gd, entry, apply, Subjects.target())).thenReturn(List.of(creature));
        when(subjectResolutionService.bindChosenValues(gd, entry, apply, printed)).thenReturn(bound);

        handler.resolve(gd, entry, apply);

        assertThat(gd.floatingEffectsOnPermanent(creature.getId(), CanBeBlockedOnlyByFilterEffect.class))
                .extracting(FloatingContinuousEffect::effect)
                .containsExactly(new CanBeBlockedOnlyByFilterEffect(bound, "those creatures"));
    }

    @Test
    @DisplayName("A target is a creature, harmed only when the rule harms it; another subject declares no target")
    void declaresTheTargetTheSubjectNames() {
        var rule = new CantBeRegeneratedEffect();
        assertThat(ApplyRuleToPermanentEffect.untilEndOfTurn(rule, Subjects.target()).targetSpec())
                .isEqualTo(TargetSpec.benign(TargetPredicates.creature()));
        assertThat(ApplyRuleToPermanentEffect.untilEndOfTurn(rule, Subjects.target()).asHarmful().targetSpec())
                .isEqualTo(TargetSpec.harmful(TargetPredicates.creature()));
        assertThat(ApplyRuleToPermanentEffect.untilEndOfTurn(rule, Subjects.source()).asHarmful().targetSpec()
                .declaredTarget()).isNull();
        assertThatThrownBy(() -> ApplyRuleToPermanentEffect.untilEndOfTurn(rule, Subjects.creaturesYouControl()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private Permanent permanent() {
        Card card = new Card();
        card.setName("Creature");
        return new Permanent(card);
    }

    private StackEntry entry(ApplyRuleToPermanentEffect effect) {
        Card source = new Card();
        source.setName("Source");
        return new StackEntry(StackEntryType.SORCERY_SPELL, source, playerId, "Source",
                new ArrayList<>(List.of(effect)), 0);
    }
}
