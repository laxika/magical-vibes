package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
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
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private CopyControllerCastSpellEffectHandler spellCopier;
    @Mock private CopyControllerActivatedAbilityEffectHandler abilityCopier;

    private CopySpellOrAbilityEffectHandler handler;
    private GameData gd;
    private UUID you;
    private UUID opponent;

    @BeforeEach
    void setUp() {
        handler = new CopySpellOrAbilityEffectHandler(gameLogService, targetLegalityService, spellCopier,
                abilityCopier);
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
        when(targetLegalityService.matchesStackEntryPredicate(gd, spell, INSTANTS_AND_ABILITIES, you))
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
        when(targetLegalityService.matchesStackEntryPredicate(gd, activated, INSTANTS_AND_ABILITIES, you))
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
        when(targetLegalityService.matchesStackEntryPredicate(gd, spell, INSTANTS_AND_ABILITIES, you))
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
