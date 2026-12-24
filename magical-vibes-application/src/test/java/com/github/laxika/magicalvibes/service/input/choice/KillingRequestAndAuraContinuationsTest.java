package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.WarpWorldService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.LandEquilibriumSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CelestialJudgmentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.MaySacrificeForCounterSupport;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Permanent choice continuations: kills, mana recipients, cast and activation requests, Aura placement")
class KillingRequestAndAuraContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private GameQueryService gameQueryService;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.add(alice.getId());
        gameData.playerIds.add(bob.getId());
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        gameQueryService = mock(GameQueryService.class);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private void awaitSomething() {
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(alice.getId(), null, null, null,
                List.of("A"), "Next"));
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(bean);
        return provider;
    }

    @Nested
    @DisplayName("A permanent chosen to die")
    class Kills {

        private DestructionSupport destructionSupport;
        private ExileSupport exileSupport;
        private LandEquilibriumSupport landEquilibriumSupport;
        private CelestialJudgmentEffectHandler celestialJudgmentEffectHandler;
        private KillingChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            destructionSupport = mock(DestructionSupport.class);
            exileSupport = mock(ExileSupport.class);
            landEquilibriumSupport = mock(LandEquilibriumSupport.class);
            celestialJudgmentEffectHandler = mock(CelestialJudgmentEffectHandler.class);
            continuation = new KillingChoiceContinuation(gameQueryService, mock(GameLogService.class),
                    mock(PermanentRemovalService.class), destructionSupport, mock(DepartureService.class),
                    exileSupport, mock(MaySacrificeForCounterSupport.class), mock(BattlefieldEntryService.class),
                    celestialJudgmentEffectHandler, provider(landEquilibriumSupport),
                    provider(mock(TriggeredAbilityStackService.class)));
        }

        @Test
        @DisplayName("Every kill but an exile kills before it changes anything")
        void everyKillButExileKillsFirst() {
            assertThat(continuation.killsBeforeChangingAnything(
                    new PermanentChoiceContext.SacrificeCreature(alice.getId()), UUID.randomUUID())).isTrue();
            assertThat(continuation.killsBeforeChangingAnything(
                    new PermanentChoiceContext.LegendRule("Isamaru"), UUID.randomUUID())).isTrue();
            assertThat(continuation.killsBeforeChangingAnything(
                    new PermanentChoiceContext.DestroyChosenCreature(alice.getId(), "Slay", false, false),
                    UUID.randomUUID())).isTrue();
            assertThat(continuation.killsBeforeChangingAnything(
                    new PermanentChoiceContext.DestroyChosenCreature(alice.getId(), "Banish", true, false),
                    UUID.randomUUID())).isFalse();
        }

        @Test
        @DisplayName("A creature to sacrifice that is gone is refused")
        void goneSacrificeRefused() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.SacrificeCreature(alice.getId()), UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Target creature no longer exists");
        }

        @Test
        @DisplayName("A land for Land Equilibrium its sacrificer no longer controls is refused")
        void landEquilibriumLandOfAnotherPlayerRefused() {
            Permanent land = new Permanent(card("Forest"));
            gameData.playerBattlefields.put(bob.getId(), new java.util.ArrayList<>(List.of(land)));
            gameData.playerBattlefields.put(alice.getId(), new java.util.ArrayList<>());
            when(gameQueryService.findPermanentById(gameData, land.getId())).thenReturn(land);
            when(gameQueryService.isLand(gameData, land)).thenReturn(true);

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.LandEquilibriumSacrifice(alice.getId(), card("Island"), null, 1),
                    land.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Chosen land no longer exists");
        }

        @Test
        @DisplayName("A synchronous follow-up with no resolution to put it in is refused before anything is sacrificed")
        void synchronousFollowUpWithoutResolutionRefused() {
            Permanent chosen = new Permanent(card("Bear"));
            when(gameQueryService.findPermanentById(gameData, chosen.getId())).thenReturn(chosen);
            var context = new PermanentChoiceContext.SacrificePermanentThen(alice.getId(), card("Source"),
                    mock(com.github.laxika.magicalvibes.model.effect.CardEffect.class), false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, chosen.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No pending effect resolution for synchronous sacrifice follow-up");
        }

        @Test
        @DisplayName("A sacrificed creature is sacrificed by its sacrificing player and the answer checks state")
        void sacrificeCreature() {
            Permanent chosen = new Permanent(card("Bear"));
            when(gameQueryService.findPermanentById(gameData, chosen.getId())).thenReturn(chosen);

            Epilogue ending = continuation.apply(gameData, alice,
                    new PermanentChoiceContext.SacrificeCreature(bob.getId()), chosen.getId());

            verify(destructionSupport).sacrificeAndLog(gameData, chosen, bob.getId());
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("An exiled chosen creature is exiled and tracked with its source")
        void exileChosenCreature() {
            Permanent chosen = new Permanent(card("Bear"));
            Card source = card("Banisher");
            UUID sourceId = UUID.randomUUID();
            when(gameQueryService.findPermanentById(gameData, chosen.getId())).thenReturn(chosen);

            Epilogue ending = continuation.apply(gameData, alice, new PermanentChoiceContext.DestroyChosenCreature(
                    alice.getId(), "Banisher", true, false, sourceId, source), chosen.getId());

            verify(exileSupport).exilePermanentAndTrackWithSource(gameData, chosen, sourceId, source);
            verifyNoInteractions(destructionSupport);
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A Land Equilibrium sacrifice that asks the next one ends there")
        void landEquilibriumAsksNext() {
            Permanent land = new Permanent(card("Forest"));
            Card entering = card("Island");
            when(gameQueryService.findPermanentById(gameData, land.getId())).thenReturn(land);
            when(landEquilibriumSupport.beginNext(gameData, alice.getId(), entering, null, 1)).thenReturn(true);

            Epilogue ending = continuation.apply(gameData, alice,
                    new PermanentChoiceContext.LandEquilibriumSacrifice(alice.getId(), entering, null, 2),
                    land.getId());

            verify(destructionSupport).sacrificeAndLog(gameData, land, alice.getId());
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Celestial Judgment keeps priority passes when done, and ends there when it asks the next power")
        void celestialJudgmentEndings() {
            var context = new PermanentChoiceContext.CelestialJudgmentChoice(List.of(2), 0, List.of(), "CJ");
            UUID chosen = UUID.randomUUID();

            assertThat(continuation.apply(gameData, alice, context, chosen))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            awaitSomething();
            assertThat(continuation.apply(gameData, alice, context, chosen)).isEqualTo(Epilogue.NONE);
            verify(celestialJudgmentEffectHandler, org.mockito.Mockito.times(2))
                    .completeChoice(gameData, chosen, context);
        }
    }

    @Nested
    @DisplayName("The player a mana ability adds its mana to")
    class ManaRecipients {

        private InteractionHandlerRegistry interactionHandlerRegistry;
        private ManaRecipientChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            interactionHandlerRegistry = mock(InteractionHandlerRegistry.class);
            ManaChoiceSupport manaChoiceSupport = mock(ManaChoiceSupport.class);
            org.mockito.Mockito.lenient().when(manaChoiceSupport.addingProducedMana(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                    .thenAnswer(call -> ((java.util.function.Supplier<?>) call.getArgument(1)).get());
            continuation = new ManaRecipientChoiceContinuation(mock(GameLogService.class),
                    provider(interactionHandlerRegistry), manaChoiceSupport);
        }

        @Test
        @DisplayName("Mana of a fixed color goes into the chosen player's pool without resuming a parked resolution")
        void fixedColorAddsMana() {
            ManaPool pool = new ManaPool();
            gameData.playerManaPools.put(bob.getId(), pool);
            var context = new PermanentChoiceContext.ManaAbilityAddToChosenPlayer(ManaColor.GREEN, 3, null,
                    "Valleymaker", false, alice.getId());

            Epilogue ending = continuation.apply(gameData, alice, context, bob.getId());

            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(3);
            assertThat(ending).isEqualTo(Epilogue.WITHOUT_RESUMING_PARKED);
        }

        @Test
        @DisplayName("Mana of any color asks the chosen player the color and ends there")
        void anyColorAsksTheColor() {
            var context = new PermanentChoiceContext.ManaAbilityAddToChosenPlayer(ManaColor.GREEN, 1, null,
                    "Source", true, alice.getId());

            Epilogue ending = continuation.apply(gameData, alice, context, bob.getId());

            ArgumentCaptor<PendingInteraction.ColorChoice> asked =
                    ArgumentCaptor.forClass(PendingInteraction.ColorChoice.class);
            verify(interactionHandlerRegistry).begin(eq(gameData), asked.capture());
            assertThat(asked.getValue().playerId()).isEqualTo(bob.getId());
            assertThat(asked.getValue().context()).isInstanceOfSatisfying(ChoiceContext.ManaColorChoice.class,
                    choice -> {
                        assertThat(choice.recipientPlayerId()).isEqualTo(bob.getId());
                        assertThat(choice.abilityControllerId()).isEqualTo(alice.getId());
                    });
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("A permanent a cast or activation asked for")
    class Requests {

        private AbilityActivationPipeline abilityActivationPipeline;
        private AbilityActivationService abilityActivationService;
        private CastSessionService castSessionService;
        private RequestAgainChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            abilityActivationPipeline = mock(AbilityActivationPipeline.class);
            abilityActivationService = mock(AbilityActivationService.class);
            castSessionService = mock(CastSessionService.class);
            continuation = new RequestAgainChoiceContinuation(gameQueryService,
                    provider(mock(LibraryChoiceHandlerService.class)), provider(abilityActivationPipeline),
                    provider(abilityActivationService), provider(mock(SpellCastingService.class)),
                    provider(castSessionService), provider(mock(CastTargetSupport.class)));
        }

        @Test
        @DisplayName("A cost answer with no activation of the answering player pending is refused")
        void costWithoutPendingActivationRefused() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.ActivatedAbilityCostChoice(alice.getId(), UUID.randomUUID(), null, 1),
                    UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No pending activation");
        }

        @Test
        @DisplayName("An opponent-chosen target from anyone but that opponent is refused")
        void opponentTargetFromAnotherPlayerRefused() {
            var context = new PermanentChoiceContext.ActivatedAbilityOpponentTarget(alice.getId(), bob.getId(),
                    UUID.randomUUID(), 0, null, UUID.randomUUID(), null);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not the player who chooses this target");
        }

        @Test
        @DisplayName("An opponent-chosen target whose ability's source is gone is refused")
        void opponentTargetWithSourceGoneRefused() {
            var context = new PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget(alice.getId(), bob.getId(),
                    UUID.randomUUID(), 0, null, null);

            assertThatThrownBy(() -> continuation.validate(gameData, bob, context, UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Source permanent no longer exists");
        }

        @Test
        @DisplayName("The payer's own id closes a cost that takes any number of permanents; another id pays it")
        void costAnswers() {
            var context = new PermanentChoiceContext.ActivatedAbilityCostChoice(alice.getId(), UUID.randomUUID(),
                    null, 1);
            UUID crew = UUID.randomUUID();

            assertThat(continuation.apply(gameData, alice, context, alice.getId())).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, context, crew)).isEqualTo(Epilogue.NONE);

            verify(abilityActivationPipeline).closeCost(gameData, alice);
            verify(abilityActivationPipeline).answerPermanentCost(gameData, alice, crew);
        }

        @Test
        @DisplayName("A cast step's one target makes the cast again with it")
        void castStepTarget() {
            var context = new PermanentChoiceContext.CastStepTargets(null);
            UUID target = UUID.randomUUID();

            Epilogue ending = continuation.apply(gameData, alice, context, target);

            verify(castSessionService).answerTargets(gameData, List.of(target), true, context);
            assertThat(ending).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("What a pending Aura enchants")
    class AuraPlacement {

        private AuraAttachmentService auraAttachmentService;
        private BattlefieldEntryService battlefieldEntryService;
        private PendingAuraPlacementContinuation continuation;
        private Card aura;
        private Permanent host;
        private ReturnCardFromGraveyardEffect graveyardReturn;
        private EnterWithCountersEffect entryReplacement;
        private Card original;

        @BeforeEach
        void setUp() {
            auraAttachmentService = mock(AuraAttachmentService.class);
            battlefieldEntryService = mock(BattlefieldEntryService.class);
            continuation = new PendingAuraPlacementContinuation(gameQueryService, mock(GameLogService.class),
                    auraAttachmentService, mock(EquipSupport.class), battlefieldEntryService,
                    mock(CreatureControlService.class), provider(mock(WarpWorldService.class)));
            aura = card("Pacifism");
            aura.setSubtypes(List.of(CardSubtype.AURA));
            original = card("Pacifism");
            host = new Permanent(card("Bear"));
            when(gameQueryService.findPermanentById(gameData, host.getId())).thenReturn(host);
            graveyardReturn = mock(ReturnCardFromGraveyardEffect.class);
            entryReplacement = mock(EnterWithCountersEffect.class);
            gameData.interaction.setPendingAuraCard(aura);
            gameData.interaction.setPendingAuraOriginalCard(original);
            gameData.interaction.setPendingAuraOwnerId(bob.getId());
            gameData.interaction.setPendingAuraEntryReplacement(entryReplacement);
            gameData.interaction.setPendingAuraGraveyardReturn(graveyardReturn);
        }

        @Test
        @DisplayName("A permanent the Aura can't enchant is refused and every pending Aura field stays")
        void illegalHostRefusedKeepingFields() {
            when(auraAttachmentService.canEnchant(gameData, aura, bob.getId(), host)).thenReturn(false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.PendingAuraPlacement(), host.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aura cannot enchant that permanent");

            assertThat(gameData.interaction.pendingAuraCard()).isSameAs(aura);
            assertThat(gameData.interaction.pendingAuraOwnerId()).isEqualTo(bob.getId());
            assertThat(gameData.interaction.consumePendingAuraOriginalCard()).isSameAs(original);
            assertThat(gameData.interaction.consumePendingAuraEntryReplacement()).isSameAs(entryReplacement);
            assertThat(gameData.interaction.consumePendingAuraGraveyardReturn()).isSameAs(graveyardReturn);
        }

        @Test
        @DisplayName("A permanent that is gone is refused")
        void goneHostRefused() {
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.PendingAuraPlacement(), UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Target permanent no longer exists");
        }

        @Test
        @DisplayName("An Aura that enchants cards in graveyards accepts only a card it could enchant")
        void graveyardHostValidated() {
            Card creature = card("Bear");
            when(auraAttachmentService.enchantsGraveyardCard(aura)).thenReturn(true);
            when(auraAttachmentService.enchantableObjects(gameData, aura, bob.getId())).thenReturn(
                    new AuraAttachmentService.EnchantableObjects(List.of(), List.of(), List.of(creature)));

            continuation.validate(gameData, alice, new PermanentChoiceContext.PendingAuraPlacement(), creature.getId());
            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.PendingAuraPlacement(), host.getId()))
                    .hasMessage("Aura cannot enchant that card");
        }

        @Test
        @DisplayName("An answer with no Aura pending is refused")
        void noPendingAuraRefused() {
            gameData.interaction.consumePendingAuraCard();

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new PermanentChoiceContext.PendingAuraPlacement(), host.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No Aura is waiting to be put onto the battlefield");
        }

        @Test
        @DisplayName("A legal host takes every pending Aura field; the Aura enters attached under its owner's control")
        void legalHostPlacesAura() {
            when(auraAttachmentService.canEnchant(gameData, aura, bob.getId(), host)).thenReturn(true);

            continuation.validate(gameData, alice, new PermanentChoiceContext.PendingAuraPlacement(), host.getId());
            Epilogue ending = continuation.apply(gameData, alice, new PermanentChoiceContext.PendingAuraPlacement(),
                    host.getId());

            ArgumentCaptor<Permanent> entered = ArgumentCaptor.forClass(Permanent.class);
            verify(battlefieldEntryService).putPermanentOntoBattlefield(eq(gameData), eq(bob.getId()),
                    entered.capture(), any(), eq(List.of()), eq(entryReplacement));
            assertThat(entered.getValue().getAttachedTo()).isEqualTo(host.getId());
            assertThat(gameData.interaction.pendingAuraCard()).isNull();
            assertThat(gameData.interaction.pendingAuraOwnerId()).isNull();
            assertThat(gameData.interaction.consumePendingAuraOriginalCard()).isNull();
            assertThat(gameData.interaction.consumePendingAuraEntryReplacement()).isNull();
            assertThat(gameData.interaction.consumePendingAuraGraveyardReturn()).isNull();
            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }
}
