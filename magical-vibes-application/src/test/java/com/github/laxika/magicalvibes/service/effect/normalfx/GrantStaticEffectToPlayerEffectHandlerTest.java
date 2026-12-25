package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SpellsWithChosenNameCantBeCastEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.LimitSpellsPerTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SpellLimitScope;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.FloatedRuleFixingService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrantStaticEffectToPlayerEffectHandlerTest {

    @Mock
    private SubjectResolutionService subjectResolutionService;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;
    @Mock
    private GameLogService gameLogService;

    private GrantStaticEffectToPlayerEffectHandler handler;
    private GameData gd;
    private UUID playerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.orderedPlayerIds.addAll(List.of(playerId, opponentId));
        gd.playerIds.addAll(List.of(playerId, opponentId));
        handler = new GrantStaticEffectToPlayerEffectHandler(subjectResolutionService, gameQueryService,
                new FloatedRuleFixingService(subjectResolutionService, gameQueryService, amountEvaluationService),
                predicateEvaluationService, gameLogService);
    }

    @Test
    @DisplayName("A floated rule's target player is fixed to the player it names as the effect begins")
    void fixesTargetPlayerAsTheEffectBegins() {
        PlayerSubject target = Subjects.targetPlayerDeclaredElsewhere();
        var grant = GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                AllowCastFromTopOfLibraryEffect.anySpell().fromLibrariesOf(target));
        StackEntry entry = entry(grant);
        when(subjectResolutionService.players(gd, entry, grant, target)).thenReturn(List.of(opponentId));
        when(subjectResolutionService.players(gd, entry, grant, Subjects.you())).thenReturn(List.of(playerId));

        handler.resolve(gd, entry, grant);

        assertThat(gd.floatingEffectsOnPlayer(playerId, AllowCastFromTopOfLibraryEffect.class))
                .singleElement()
                .extracting(fe -> ((AllowCastFromTopOfLibraryEffect) fe.effect()).libraryOwners())
                .isEqualTo(Subjects.player(opponentId));
    }

    @Test
    @DisplayName("A subject that needs no stack entry is kept as written")
    void keepsStaticSubjects() {
        var grant = GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                AllowCastFromTopOfLibraryEffect.anySpell().fromLibrariesOf(Subjects.eachPlayer()));
        StackEntry entry = entry(grant);
        when(subjectResolutionService.players(gd, entry, grant, Subjects.you())).thenReturn(List.of(playerId));

        handler.resolve(gd, entry, grant);

        assertThat(gd.floatingEffectsOnPlayer(playerId, AllowCastFromTopOfLibraryEffect.class))
                .singleElement()
                .extracting(fe -> ((AllowCastFromTopOfLibraryEffect) fe.effect()).libraryOwners())
                .isEqualTo(Subjects.eachPlayer());
    }

    @Test
    @DisplayName("A rule whose target player names nobody floats nothing")
    void floatsNothingWhenTheSubjectNamesNobody() {
        PlayerSubject target = Subjects.targetPlayerDeclaredElsewhere();
        var grant = GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                AllowCastFromTopOfLibraryEffect.anySpell().fromLibrariesOf(target));
        StackEntry entry = entry(grant);
        when(subjectResolutionService.players(gd, entry, grant, target)).thenReturn(List.of());

        handler.resolve(gd, entry, grant);

        assertThat(gd.floatingEffectsOnPlayer(playerId, AllowCastFromTopOfLibraryEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("A rule about the chosen name is bound to the name this resolution chose")
    void bindsTheChosenName() {
        var grant = GrantStaticEffectToPlayerEffect.untilYourNextTurn(new SpellsWithChosenNameCantBeCastEffect(true));
        StackEntry entry = entry(grant);
        entry.setChosenCardName("Island");
        when(subjectResolutionService.players(gd, entry, grant, Subjects.you())).thenReturn(List.of(playerId));

        handler.resolve(gd, entry, grant);

        assertThat(gd.floatingEffectsOnPlayer(playerId, SpellsWithChosenNameCantBeCastEffect.class))
                .singleElement().satisfies(fe -> assertThat(fe.effect())
                        .isEqualTo(new SpellsWithChosenNameCantBeCastEffect(true).about("Island")));
    }

    @Test
    @DisplayName("A rule about the chosen name floats nothing when no name was chosen")
    void floatsNothingWithoutAChosenName() {
        var grant = GrantStaticEffectToPlayerEffect.untilYourNextTurn(new SpellsWithChosenNameCantBeCastEffect(true));

        handler.resolve(gd, entry(grant), grant);

        assertThat(gd.floatingEffectsOfTypes(SpellsWithChosenNameCantBeCastEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("The amounts of a damage bonus and of a spell limit are fixed as the effect begins")
    void fixesAmounts() {
        var bonus = new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(new XValue(), true)
                .toAnyPermanentOrPlayer();
        var limit = new LimitSpellsPerTurnEffect(new XValue(), SpellLimitScope.CONTROLLER);
        for (var rule : List.of(bonus, limit)) {
            var grant = GrantStaticEffectToPlayerEffect.untilEndOfTurn(rule);
            StackEntry entry = entry(grant);
            when(subjectResolutionService.players(gd, entry, grant, Subjects.you())).thenReturn(List.of(playerId));
            when(amountEvaluationService.evaluate(eq(gd), eq(new XValue()), any(AmountContext.class))).thenReturn(3);

            handler.resolve(gd, entry, grant);
        }

        assertThat(gd.floatingEffectsOnPlayer(playerId,
                AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect.class))
                .singleElement().satisfies(fe -> assertThat(fe.effect()).isEqualTo(
                        new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(new Fixed(3), true)
                                .toAnyPermanentOrPlayer()));
        assertThat(gd.floatingEffectsOnPlayer(playerId, LimitSpellsPerTurnEffect.class))
                .singleElement().satisfies(fe -> assertThat(((LimitSpellsPerTurnEffect) fe.effect()).maxSpells())
                        .isEqualTo(3));
    }

    private StackEntry entry(GrantStaticEffectToPlayerEffect effect) {
        Card source = new Card();
        source.setName("Source");
        return new StackEntry(StackEntryType.SORCERY_SPELL, source, playerId, "Source",
                new ArrayList<>(List.of(effect)), 0);
    }

    @Test
    @DisplayName("A rule over a set is logged as what it says about whose creatures")
    void logsWhatARuleOverASetSays() {
        gd.playerIdToName.put(opponentId, "Opponent");
        when(subjectResolutionService.lastingRule(any(), any(), any(), any(PermanentSubject.ControlledBy.class)))
                .thenReturn(new PermanentIsCreaturePredicate());
        when(subjectResolutionService.lastingRule(any(), any(), any(), any(PermanentSubject.Except.class)))
                .thenReturn(new PermanentIsCreaturePredicate());
        when(subjectResolutionService.players(any(), any(), any(), any())).thenReturn(List.of(opponentId));
        var theirs = Subjects.controlledBy(Subjects.eachOpponent());
        var log = ArgumentCaptor.forClass(GameLogEntry.class);

        for (CardEffect rule : List.of(new CantBlockEffect(theirs), new CantAttackEffect(Subjects.allCreatures()),
                new CantBlockEffect(Subjects.except(theirs, Subjects.source())),
                new CantAttackEffect(Subjects.except(Subjects.allCreatures(), Subjects.source())))) {
            var grant = GrantStaticEffectToPlayerEffect.untilEndOfTurn(rule);
            handler.resolve(gd, entry(grant), grant);
        }

        verify(gameLogService, times(4)).append(any(), log.capture());
        assertThat(log.getAllValues()).extracting(GameLogEntry::plainText).containsExactly(
                "Creatures controlled by Opponent can't block until end of turn.",
                "Matching creatures can't attack until end of turn.",
                "Other creatures controlled by Opponent can't block until end of turn.",
                "Other creatures can't attack until end of turn.");
    }
}
