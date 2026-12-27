package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterDelayedStepTriggerEffectHandlerTest {

    @Mock
    private SubjectResolutionService subjectResolutionService;
    @InjectMocks
    private RegisterDelayedStepTriggerEffectHandler handler;

    private GameData gd;
    private UUID player1Id;
    private Card aura;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        aura = new Card();
        aura.setName("Aura");
    }

    private static RegisterDelayedStepTriggerEffect returnAttachedToWhatWasPut() {
        return RegisterDelayedStepTriggerEffect.aboutCardAtNext(Triggers.endStep(ActivePlayer.ANY),
                        Subjects.sourceCard(),
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceCard())
                                .attachedTo(Subjects.returnedThisResolution()))
                .alsoAboutPutOntoBattlefield();
    }

    private void resolve(RegisterDelayedStepTriggerEffect effect, List<UUID> put) {
        StackEntry entry = TestStackDoor.triggered(aura, player1Id, "Aura", new ArrayList<>(List.of(effect)), 0,
                (UUID) null);
        entry.recordStep(StepKind.RETURN, StepOutcome.ofObjects(put, List.of()));
        when(subjectResolutionService.locatedCards(gd, entry, effect, Subjects.sourceCard()))
                .thenReturn(List.of(new SubjectResolutionService.LocatedCard(aura, Zone.GRAVEYARD, player1Id)));
        handler.resolve(gd, entry, effect);
    }

    @Nested
    @DisplayName("An ability about a card in a graveyard and about what a put step put")
    class AboutCardAndPutStep {

        @Test
        @DisplayName("Is about the card in its graveyard stay and carries the permanent the step put")
        void carriesTheCardAndThePutPermanent() {
            Permanent creature = new Permanent(new Card());
            gd.playerBattlefields.get(player1Id).add(creature);

            resolve(returnAttachedToWhatWasPut(), List.of(creature.getId()));

            assertThat(gd.temporaryGlobalTriggeredAbilities).hasSize(1);
            TemporaryGlobalTriggeredAbility delayed = gd.temporaryGlobalTriggeredAbilities.getFirst();
            assertThat(delayed.referents().cardIds()).containsExactly(aura.getId());
            assertThat(delayed.referents().stepResults().outcome(StepKind.RETURN).objectIds())
                    .containsExactly(creature.getId());
        }

        @Test
        @DisplayName("Is not made when the put step put nothing")
        void notMadeWhenNothingWasPut() {
            resolve(returnAttachedToWhatWasPut(), List.of());

            assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
        }

        @Test
        @DisplayName("Is not made when what the put step put has already left the battlefield")
        void notMadeWhenThePutPermanentLeft() {
            resolve(returnAttachedToWhatWasPut(), List.of(UUID.randomUUID()));

            assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
        }

        @Test
        @DisplayName("Can only be made of an ability about a card")
        void onlyOfAnAbilityAboutACard() {
            assertThatThrownBy(() -> RegisterDelayedStepTriggerEffect.atNext(Triggers.endStep(ActivePlayer.ANY),
                    new PutCardsOntoBattlefieldEffect(Subjects.sourceCard())).alsoAboutPutOntoBattlefield())
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("An ability about what a put step put, of a source its cost exiled")
    class AboutPutStepWithSourceInExile {

        private StepOutcome exiledSource(Zone sourceZone) {
            Permanent creature = new Permanent(new Card());
            gd.playerBattlefields.get(player1Id).add(creature);
            var effect = RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                    new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE)));
            StackEntry entry = TestStackDoor.triggered(aura, player1Id, "Aura", new ArrayList<>(List.of(effect)), 0,
                    (UUID) null);
            entry.recordStep(StepKind.RETURN, StepOutcome.ofObjects(List.of(creature.getId()), List.of()));
            when(subjectResolutionService.locatedCards(gd, entry, effect, Subjects.sourceCard()))
                    .thenReturn(List.of(new SubjectResolutionService.LocatedCard(aura, sourceZone, player1Id)));
            handler.resolve(gd, entry, effect);
            return gd.temporaryGlobalTriggeredAbilities.getFirst().referents().stepResults().outcome(StepKind.EXILE);
        }

        @Test
        @DisplayName("Carries the source in its exile stay")
        void carriesTheSourceInItsExile() {
            assertThat(exiledSource(Zone.EXILE).movedCards()).singleElement()
                    .satisfies(moved -> {
                        assertThat(moved.cardId()).isEqualTo(aura.getId());
                        assertThat(moved.zone()).isEqualTo(Zone.EXILE);
                    });
        }

        @Test
        @DisplayName("Carries no source that is somewhere else")
        void carriesNoSourceElsewhere() {
            assertThat(exiledSource(Zone.GRAVEYARD).movedCards()).isEmpty();
        }
    }
}
