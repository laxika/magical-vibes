package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AsThisBecomesAttachedEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseCardNameAtResolutionEffectHandler;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttachmentTriggersTest {

    private static final CardEffect COPY = BecomeCopyOfSubjectEffect.of(Subjects.chosenPermanent())
            .by(Subjects.triggering()).lasting(Duration.WHILE_ATTACHED);

    @Mock private EventAbilitySupport abilities;
    @Mock private GameQueryService gameQueryService;
    @Mock private PlayerInputService playerInputService;
    @Mock private TriggeredAbilityQueueService triggeredAbilityQueueService;
    @Mock private ChooseCardNameAtResolutionEffectHandler chooseCardNameHandler;
    @Mock private EffectResolutionService effectResolutionService;

    private AttachmentTriggers attachmentTriggers;
    private GameData gameData;
    private UUID controllerId;

    @BeforeEach
    void setUp() {
        attachmentTriggers = new AttachmentTriggers(abilities, gameQueryService, playerInputService,
                triggeredAbilityQueueService, chooseCardNameHandler, effectResolutionService);
        controllerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", controllerId, "Player");
    }

    @Nested
    @DisplayName("An Aura that entered attached")
    class AuraEnteredAttached {

        @Test
        @DisplayName("Applies its as-it-becomes-attached ability with the enchanted permanent as the triggering permanent")
        void appliesWithEnchantedPermanentAsTriggering() {
            Permanent enchanted = new Permanent(creature());
            Permanent aura = aura(COPY);
            aura.setAttachedTo(enchanted.getId());
            when(gameQueryService.findPermanentById(gameData, enchanted.getId())).thenReturn(enchanted);
            when(gameQueryService.findPermanentController(gameData, aura.getId())).thenReturn(controllerId);
            when(gameQueryService.getActiveStaticEffects(gameData, aura))
                    .thenReturn(List.copyOf(aura.getCard().getStaticEffects()));

            attachmentTriggers.auraEnteredAttached(gameData, aura);

            ArgumentCaptor<StackEntry> carrier = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gameData), carrier.capture());
            assertThat(carrier.getValue().getEffectsToResolve()).containsExactly(COPY);
            assertThat(carrier.getValue().getTriggeringPermanentId()).isEqualTo(enchanted.getId());
            assertThat(carrier.getValue().getSourcePermanentId()).isEqualTo(aura.getId());
            assertThat(carrier.getValue().getControllerId()).isEqualTo(controllerId);
        }

        @Test
        @DisplayName("Does nothing for an Aura that is not attached")
        void unattachedAuraDoesNothing() {
            attachmentTriggers.auraEnteredAttached(gameData, aura(COPY));

            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("Does nothing for an attached permanent that is not an Aura")
        void nonAuraDoesNothing() {
            Card equipment = new Card();
            equipment.setName("Headdress");
            equipment.setType(CardType.ARTIFACT);
            equipment.setSubtypes(List.of(CardSubtype.EQUIPMENT));
            equipment.addStaticEffect(new AsThisBecomesAttachedEffect(COPY));
            Permanent attached = new Permanent(equipment);
            attached.setAttachedTo(UUID.randomUUID());

            attachmentTriggers.auraEnteredAttached(gameData, attached);

            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }
    }

    @Nested
    @DisplayName("An Equipment that became attached")
    class EquipmentBecameAttached {

        @Test
        @DisplayName("Is reported when it is an Equipment only through an effect")
        void equipmentByEffectBecomesAttached() {
            Permanent artifact = attachedArtifact(List.of());
            when(gameQueryService.hasEffectiveSubtype(gameData, artifact, CardSubtype.EQUIPMENT)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, artifact.getId())).thenReturn(controllerId);
            when(gameQueryService.getActiveStaticEffects(gameData, artifact))
                    .thenReturn(List.copyOf(artifact.getCard().getStaticEffects()));

            attachmentTriggers.equipmentBecameAttached(gameData, artifact, null);

            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gameData), any());
        }

        @Test
        @DisplayName("Is not reported when an effect took its Equipment subtype")
        void formerEquipmentIsNotReported() {
            Permanent artifact = attachedArtifact(List.of(CardSubtype.EQUIPMENT));

            attachmentTriggers.equipmentBecameAttached(gameData, artifact, null);

            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        private Permanent attachedArtifact(List<CardSubtype> subtypes) {
            Permanent host = new Permanent(creature());
            Card card = new Card();
            card.setName("Headdress");
            card.setType(CardType.ARTIFACT);
            card.setSubtypes(subtypes);
            card.addStaticEffect(new AsThisBecomesAttachedEffect(COPY));
            Permanent artifact = new Permanent(card);
            artifact.setAttachedTo(host.getId());
            lenient().when(gameQueryService.findPermanentById(gameData, host.getId())).thenReturn(host);
            lenient().when(gameQueryService.isCreature(gameData, host)).thenReturn(true);
            return artifact;
        }
    }

    private static Permanent aura(CardEffect asAttaches) {
        Card card = new Card();
        card.setName("Alteration");
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        card.addStaticEffect(new AsThisBecomesAttachedEffect(asAttaches));
        return new Permanent(card);
    }

    private static Card creature() {
        Card card = new Card();
        card.setName("Bears");
        card.setType(CardType.CREATURE);
        return card;
    }
}
