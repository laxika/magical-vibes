package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CopySpellOrAbilityEffectHandlerTest {

    private static final StackEntryPredicate INSTANTS_AND_ABILITIES =
            new StackEntryTypeInPredicate(StackEntryType.abilitiesAnd(StackEntryType.INSTANT_SPELL));

    @Mock private GameLogService gameLogService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private CopyControllerCastSpellEffectHandler spellCopier;
    @Mock private CopyControllerActivatedAbilityEffectHandler abilityCopier;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private CopySpellOrAbilityEffectHandler handler;
    private GameData gd;
    private UUID you;
    private UUID opponent;

    @BeforeEach
    void setUp() {
        handler = new CopySpellOrAbilityEffectHandler(gameLogService, predicateEvaluationService, spellCopier,
                abilityCopier, amountEvaluationService, subjectResolutionService);
        you = UUID.randomUUID();
        opponent = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", you, "You");
    }

    @Test
    @DisplayName("A triggering spell is copied once for the copying ability's controller, as one copy event")
    void copiesTheTriggeringSpellForTheAbilitysController() {
        StackEntry spell = spell("Shock", opponent);
        gd.stack.add(spell);
        StackEntry trigger = ability(StackEntryType.TRIGGERED_ABILITY, "Watcher", you);
        trigger.setTriggeringCardId(spell.getCard().getId());

        handler.resolve(gd, trigger, CopySpellOrAbilityEffect.triggering().withCopies(2)
                .permanentSpellCopiesAreTokens());

        ArgumentCaptor<CopyControllerCastSpellEffect> copy = ArgumentCaptor.forClass(CopyControllerCastSpellEffect.class);
        verify(spellCopier).resolve(same(gd), same(trigger), copy.capture());
        assertThat(copy.getValue().spellSnapshot()).isSameAs(spell);
        assertThat(copy.getValue().castingPlayerId()).isEqualTo(you);
        assertThat(copy.getValue().copies()).isEqualTo(2);
        assertThat(copy.getValue().permanentSpellToken()).isTrue();
        assertThat(copy.getValue().mayChooseNewTargets()).isTrue();
        assertThat(trigger.getResolutionResults().outcome(StepKind.COPY_SPELL)).isNotNull();
        verifyNoInteractions(abilityCopier);
    }

    @Test
    @DisplayName("A triggering activated ability is copied once per copy as it was activated, with its ability")
    void copiesTheTriggeringActivatedAbilityOncePerCopy() {
        StackEntry activated = ability(StackEntryType.ACTIVATED_ABILITY, "Pinger", you);
        ActivatedAbility pinger = new ActivatedAbility(true, null, List.of(), "Ping");
        StackEntry trigger = ability(StackEntryType.TRIGGERED_ABILITY, "Watcher", you);
        trigger.setTriggeringSpell(activated);
        trigger.setTriggeringActivatedAbility(pinger);

        handler.resolve(gd, trigger, CopySpellOrAbilityEffect.triggering().withCopies(2));

        verify(abilityCopier, times(2)).copy(same(gd), same(trigger), same(trigger.getTriggeringSpellSnapshot()),
                eq(you), same(pinger));
        verifyNoInteractions(spellCopier);
    }

    @Test
    @DisplayName("A target spell on the stack that still matches the filter is copied for the copier")
    void copiesTheTargetSpell() {
        StackEntry spell = spell("Shock", opponent);
        gd.stack.add(spell);
        StackEntry favor = spell("Return the Favor", you);
        favor.setTargetId(spell.getCard().getId());
        when(predicateEvaluationService.matchesStackEntryPredicate(gd, spell, INSTANTS_AND_ABILITIES, you))
                .thenReturn(true);

        handler.resolve(gd, favor, CopySpellOrAbilityEffect.target(INSTANTS_AND_ABILITIES));

        ArgumentCaptor<CopyControllerCastSpellEffect> copy = ArgumentCaptor.forClass(CopyControllerCastSpellEffect.class);
        verify(spellCopier).resolve(same(gd), same(favor), copy.capture());
        assertThat(copy.getValue().spellSnapshot()).isSameAs(spell);
        assertThat(copy.getValue().castingPlayerId()).isEqualTo(you);
    }

    @Test
    @DisplayName("A target ability is copied through the ability copier")
    void copiesTheTargetAbility() {
        StackEntry activated = ability(StackEntryType.ACTIVATED_ABILITY, "Pinger", opponent);
        gd.stack.add(activated);
        StackEntry favor = spell("Return the Favor", you);
        favor.setTargetId(activated.getTargetableId());
        when(predicateEvaluationService.matchesStackEntryPredicate(gd, activated, INSTANTS_AND_ABILITIES, you))
                .thenReturn(true);

        handler.resolve(gd, favor, CopySpellOrAbilityEffect.target(INSTANTS_AND_ABILITIES));

        verify(abilityCopier).copy(same(gd), same(favor), same(activated), eq(you), eq(null));
        verifyNoInteractions(spellCopier);
    }

    @Test
    @DisplayName("Nothing is copied when the target no longer matches the filter")
    void copiesNothingWhenTheTargetNoLongerMatches() {
        StackEntry spell = spell("Shock", opponent);
        gd.stack.add(spell);
        StackEntry favor = spell("Return the Favor", you);
        favor.setTargetId(spell.getCard().getId());
        when(predicateEvaluationService.matchesStackEntryPredicate(gd, spell, INSTANTS_AND_ABILITIES, you))
                .thenReturn(false);

        handler.resolve(gd, favor, CopySpellOrAbilityEffect.target(INSTANTS_AND_ABILITIES));

        verifyNoInteractions(spellCopier, abilityCopier);
    }

    @Test
    @DisplayName("Nothing is copied when the target has left the stack")
    void copiesNothingWhenTheTargetIsGone() {
        StackEntry favor = spell("Return the Favor", you);
        favor.setTargetId(UUID.randomUUID());

        handler.resolve(gd, favor, CopySpellOrAbilityEffect.target(INSTANTS_AND_ABILITIES));

        verifyNoInteractions(spellCopier, abilityCopier);
    }

    @Test
    @DisplayName("A spell that can't be copied is not copied")
    void doesNotCopyASpellThatCantBeCopied() {
        Card card = new Card();
        card.setName("Uncopyable");
        card.setType(CardType.INSTANT);
        card.setCantBeCopied(true);
        StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, card, opponent, "Uncopyable", List.of());
        gd.stack.add(spell);
        StackEntry trigger = ability(StackEntryType.TRIGGERED_ABILITY, "Watcher", you);
        trigger.setTriggeringCardId(spell.getCard().getId());

        handler.resolve(gd, trigger, CopySpellOrAbilityEffect.triggering());

        verify(spellCopier, never()).resolve(any(), any(), any());
        verify(gameLogService).append(same(gd), any());
    }

    @Test
    @DisplayName("A target spell is copied by its own target filter when the effect names none")
    void copiesTheTargetSpellByTheCardsOwnFilter() {
        StackEntry spell = spell("Shock", opponent);
        gd.stack.add(spell);
        StackEntry twincast = spell("Twincast", you);
        twincast.setTargetId(spell.getCard().getId());

        handler.resolve(gd, twincast, CopySpellOrAbilityEffect.target());

        verify(spellCopier).resolve(same(gd), same(twincast), any(CopyControllerCastSpellEffect.class));
        verifyNoInteractions(predicateEvaluationService);
    }

    @Test
    @DisplayName("The copy's exceptions reach the spell copier: colour, no new targets, a nonlegendary hasty token sacrificed at end step")
    void passesTheCopysExceptionsToTheSpellCopier() {
        StackEntry spell = spell("Shock", you);
        gd.stack.add(spell);
        StackEntry sparks = spell("Choreographed Sparks", you);
        sparks.setTargetId(spell.getCard().getId());

        handler.resolve(gd, sparks, CopySpellOrAbilityEffect.target().withColor(CardColor.RED).withoutNewTargetChoice()
                .permanentSpellCopiesAreTokens().permanentSpellCopiesGainHaste().sacrificedAtEndStep()
                .withoutSupertypes(Set.of(CardSupertype.LEGENDARY)));

        ArgumentCaptor<CopyControllerCastSpellEffect> copy = ArgumentCaptor.forClass(CopyControllerCastSpellEffect.class);
        verify(spellCopier).resolve(same(gd), same(sparks), copy.capture());
        assertThat(copy.getValue().color()).isEqualTo(CardColor.RED);
        assertThat(copy.getValue().mayChooseNewTargets()).isFalse();
        assertThat(copy.getValue().permanentSpellToken()).isTrue();
        assertThat(copy.getValue().grantHasteToPermanentSpell()).isTrue();
        assertThat(copy.getValue().sacrificeAtEndStep()).isTrue();
        assertThat(copy.getValue().removedSupertypes()).containsExactly(CardSupertype.LEGENDARY);
    }

    @Test
    @DisplayName("The player the effect names copies the spell and controls the copy")
    void copiesForTheNamedCopier() {
        StackEntry spell = spell("Shock", opponent);
        gd.stack.add(spell);
        StackEntry charlatan = ability(StackEntryType.ACTIVATED_ABILITY, "Meletis Charlatan", you);
        charlatan.setTargetId(spell.getCard().getId());
        PlayerSubject itsController = Subjects.controllerOf(Subjects.targetSpell());
        CopySpellOrAbilityEffect effect = CopySpellOrAbilityEffect.target().copiedBy(itsController);
        when(subjectResolutionService.player(gd, charlatan, effect, itsController)).thenReturn(opponent);

        handler.resolve(gd, charlatan, effect);

        ArgumentCaptor<CopyControllerCastSpellEffect> copy = ArgumentCaptor.forClass(CopyControllerCastSpellEffect.class);
        verify(spellCopier).resolve(same(gd), same(charlatan), copy.capture());
        assertThat(copy.getValue().castingPlayerId()).isEqualTo(opponent);
    }

    @Test
    @DisplayName("A counted number of copies is evaluated as the effect resolves, and none are made when it is zero")
    void countsTheCopiesAsItResolves() {
        StackEntry activated = ability(StackEntryType.ACTIVATED_ABILITY, "Pinger", you);
        gd.stack.add(activated);
        StackEntry gogo = ability(StackEntryType.ACTIVATED_ABILITY, "Gogo", you);
        gogo.setTargetId(activated.getTargetableId());
        when(amountEvaluationService.evaluate(same(gd), any(XValue.class), any())).thenReturn(3, 0);

        handler.resolve(gd, gogo, CopySpellOrAbilityEffect.target().withCopies(new XValue()));
        handler.resolve(gd, gogo, CopySpellOrAbilityEffect.target().withCopies(new XValue()));

        verify(abilityCopier, times(3)).copy(same(gd), same(gogo), same(activated), eq(you), eq(null));
    }

    private static StackEntry spell(String name, UUID controllerId) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        return new StackEntry(StackEntryType.INSTANT_SPELL, card, controllerId, name, List.of());
    }

    private static StackEntry ability(StackEntryType type, String name, UUID controllerId) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return type == StackEntryType.TRIGGERED_ABILITY
                ? TestStackDoor.triggered(card, controllerId, name + "'s ability", List.of())
                : new StackEntry(type, card, controllerId, name + "'s ability", List.of());
    }
}
