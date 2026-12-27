package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.FloatedRuleFixingService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplyRuleToPermanentEffectHandlerTest {

    @Mock
    private SubjectResolutionService subjectResolutionService;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private GameLogService gameLogService;

    private ApplyRuleToPermanentEffectHandler handler;
    private GameData gd;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        handler = new ApplyRuleToPermanentEffectHandler(subjectResolutionService,
                new FloatedRuleFixingService(subjectResolutionService, gameQueryService, amountEvaluationService),
                gameQueryService, gameLogService);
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
    @DisplayName("What can't target a permanent floats as a rule the layered pass applies, no ability of it")
    void wrapsATargetingRestriction() {
        var restriction = TargetingRestrictionEffect.opponentSpellsAndAbilities();
        var apply = ApplyRuleToPermanentEffect.untilEndOfTurn(restriction, Subjects.target());
        StackEntry entry = entry(apply);
        Permanent creature = permanent();
        when(subjectResolutionService.permanents(gd, entry, apply, Subjects.target())).thenReturn(List.of(creature));

        handler.resolve(gd, entry, apply);

        assertThat(gd.floatingEffectsOnPermanent(creature.getId(), GrantNonAbilityEffectEffect.class))
                .extracting(FloatingContinuousEffect::effect)
                .containsExactly(new GrantNonAbilityEffectEffect(
                        restriction.withOpponentsOf(playerId), Subjects.target()));
    }

    @Test
    @DisplayName("A targeting restriction over a set is one rule of the set as its words fix it now; without a player, none")
    void floatsATargetingRestrictionOverTheSet() {
        var set = (PermanentSubject.ControlledBy) Subjects.creaturesYouControl();
        var restriction = TargetingRestrictionEffect.spells();
        var apply = ApplyRuleToPermanentEffect.untilEndOfTurn(restriction, set);
        StackEntry entry = entry(apply);
        var members = new PermanentControlledByPlayerPredicate(playerId);
        when(subjectResolutionService.lastingRule(gd, entry, apply, set)).thenReturn(members, (PermanentPredicate) null);

        handler.resolve(gd, entry, apply);
        handler.resolve(gd, entry, apply);

        assertThat(gd.floatingEffects).singleElement().satisfies(floating -> {
            assertThat(floating.effect()).isEqualTo(new GrantNonAbilityEffectEffect(restriction, Subjects.target()));
            assertThat(floating.scope()).isEqualTo(members);
            assertThat(floating.affectedPermanentId()).isNull();
            assertThat(floating.duration()).isEqualTo(Duration.UNTIL_END_OF_TURN);
        });
        assertThat(apply.targetSpec()).isEqualTo(TargetSpec.NONE);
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

    @Test
    @DisplayName("A set is refused unless it is locked in, and then exactly the permanents it names now are bound")
    void locksInASetOnlyWhenTold() {
        var set = Subjects.creaturesYourOpponentsControl();
        assertThatThrownBy(() -> ApplyRuleToPermanentEffect.lockedInUntilEndOfTurn(
                new MustAttackEffect(), Subjects.target())).isInstanceOf(IllegalArgumentException.class);
        var apply = ApplyRuleToPermanentEffect.lockedInUntilEndOfTurn(new MustAttackEffect(), set);
        StackEntry entry = entry(apply);
        Permanent there = permanent();
        when(subjectResolutionService.permanents(gd, entry, apply, set)).thenReturn(List.of(there));

        handler.resolve(gd, entry, apply);

        assertThat(apply.targetSpec()).isEqualTo(TargetSpec.NONE);
        assertThat(gd.floatingEffectsOfTypes(MustAttackEffect.class)).singleElement()
                .satisfies(rule -> assertThat(rule.affectedPermanentId()).isEqualTo(there.getId()));
    }

    @Test
    @DisplayName("\"Attacks target opponent\" declares the creature and the player; the enchanted creature is found, not targeted")
    void declaresThePlayerToAttackAndTheEnchantedCreature() {
        assertThat(ApplyRuleToPermanentEffect.untilEndOfTurn(
                new MustAttackEffect().attacking(Subjects.targetPlayer(1)), Subjects.target()).targetSpec())
                .isEqualTo(TargetSpec.benign(TargetPredicates.playerOrPermanent()));
        assertThat(ApplyRuleToPermanentEffect.untilEndOfTurn(
                new MustAttackEffect().attacking(Subjects.you()), Subjects.target()).targetSpec())
                .isEqualTo(TargetSpec.benign(TargetPredicates.creature()));
        var enchanted = ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.attachedCreature());
        assertThat(enchanted.resolvesAgainstAttachedPermanent()).isTrue();
        assertThat(enchanted.targetSpec().declaredTarget()).isNull();
        assertThat(enchanted.targetSpec().selfTargeting()).isTrue();
    }

    @Test
    @DisplayName("The log names the requirement, what must be attacked and when")
    void logsTheRequirement() {
        Permanent creature = permanent();
        gd.playerIdToName.put(playerId, "Player1");
        gd.playerIds.add(playerId);

        assertThat(logged(new ApplyRuleToPermanentEffect(MustAttackEffect.target(playerId), Subjects.target(),
                Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN), creature))
                .isEqualTo("Creature must attack Player1 during its controller's next turn if able.");
        assertThat(logged(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedByAllCreaturesEffect(),
                Subjects.target()), creature))
                .isEqualTo("All creatures able to block Creature this turn do so.");
    }

    private String logged(ApplyRuleToPermanentEffect apply, Permanent permanent) {
        clearInvocations(gameLogService);
        StackEntry entry = entry(apply);
        when(subjectResolutionService.permanents(gd, entry, apply, Subjects.target())).thenReturn(List.of(permanent));
        handler.resolve(gd, entry, apply);
        ArgumentCaptor<GameLogEntry> line = ArgumentCaptor.forClass(GameLogEntry.class);
        verify(gameLogService).append(any(), line.capture());
        return line.getValue().plainText();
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
