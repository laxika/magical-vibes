package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.f.FellwarStone;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInHand;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.effect.AddManaOnEnchantedLandTapEffect;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerGainsControlOfSourceCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.model.CounterType;

@ExtendWith(MockitoExtension.class)
class AiManaManagerTest {

    private record ControllerDamageEffect(DynamicAmount damageAmount) implements DamageDealingEffect {

        @Override
        public boolean canDamageCreatures() {
            return false;
        }

        @Override
        public boolean canDamagePlayers() {
            return true;
        }

        @Override
        public boolean damagesController() {
            return true;
        }
    }

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private AbilityActivationService abilityActivationService;

    /** A spell cast whose card the payment doesn't need. */
    private static final ManaPaidFor CAST = new ManaPaidFor.Spell(null);

    private AiManaManager manager;

    private GameData gd;
    private UUID player1Id;

    @BeforeEach
    void setUp() {
        manager = new AiManaManager(
                gameQueryService, new PotentialManaService(gameQueryService, abilityActivationService));
        AiTestPlayabilityStub.runQueryScopesInline(gameQueryService);
        // Activation legality is the engine's answer, not this unit's: default to "legal" and let
        // individual tests deny a specific source.
        lenient().when(abilityActivationService.getEffectiveActivatedAbilities(any(), any()))
                .thenAnswer(call -> ((Permanent) call.getArgument(1)).getCard().getActivatedAbilities(Zone.BATTLEFIELD));
        lenient().when(abilityActivationService.canActivateAbility(any(), any(), any(), anyInt(), any()))
                .thenReturn(true);
        player1Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.playerIds.add(player1Id);
        gd.playerManaPools.put(player1Id, new ManaPool());
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
    }

    // ── Helper methods ──────────────────────────────────────────────

    /** Makes the engine refuse every ability of {@code permanent}, as a tax or a lock would. */
    private void denyActivation(Permanent permanent) {
        lenient().when(abilityActivationService.canActivateAbility(
                any(), any(), eq(permanent), anyInt(), any())).thenReturn(false);
    }

    private static Card createLand(String name, ManaColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        card.addActivatedAbility(ManaAbilities.tapFor(color));
        return card;
    }

    private static Card createCreature(String name, int power, int toughness, CardColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(color);
        card.setPower(power);
        card.setToughness(toughness);
        return card;
    }

    private static Card createManaCreature(String name, ManaColor manaColor) {
        Card card = createCreature(name, 1, 1, CardColor.GREEN);
        card.addActivatedAbility(ManaAbilities.tapFor(manaColor));
        return card;
    }

    private static Card createDualLand(String name, ManaColor color1, ManaColor color2) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        // Dual land with two activated mana abilities (tap for either color)
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new AwardManaEffect(color1)), "Add " + color1));
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new AwardManaEffect(color2)), "Add " + color2));
        return card;
    }

    private static Card createPainLand(String name, ManaColor color1, ManaColor color2) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        // Colorless tap ability (no pain)
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new AwardManaEffect(ManaColor.COLORLESS)), "Add {C}"));
        // Color ability with pain
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new AwardManaEffect(color1), DealDamageEffect.to(Subjects.you(), 1)), "Add " + color1));
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new AwardManaEffect(color2), DealDamageEffect.to(Subjects.you(), 1)), "Add " + color2));
        return card;
    }

    private static Card createAnyColorLand(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        card.addActivatedAbility(ManaAbilities.tapForAnyColor());
        return card;
    }

    private void addUntappedLand(ManaColor color) {
        addUntappedLand("Land", color);
    }

    private Permanent addUntappedLand(String name, ManaColor color) {
        Card card = createLand(name, color);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private void attachManaChoiceAura(Permanent land) {
        Card auraCard = new Card();
        auraCard.setName("Mana Aura");
        auraCard.setType(CardType.ENCHANTMENT);
        auraCard.addTrigger(Triggers.playerTapsLandForMana(),
                new AddManaOnEnchantedLandTapEffect(new AwardAnyColorManaEffect()));
        Permanent aura = new Permanent(auraCard);
        aura.setAttachedTo(land.getId());
        gd.playerBattlefields.get(player1Id).add(aura);
    }

    private Permanent addTappedLand(ManaColor color) {
        Card card = createLand("Tapped Land", color);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        perm.tap();
        gd.playerBattlefields.get(player1Id).add(perm);
        return perm;
    }

    private Permanent addUntappedCreature(String name, ManaColor manaColor) {
        Card card = createManaCreature(name, manaColor);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private Permanent addUntappedCreature(String name) {
        Card card = createCreature(name, 1, 1, CardColor.GREEN);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
        return perm;
    }

    private Permanent addUntappedCreatureWithGrantedAnyColorManaAbility(String name) {
        Permanent permanent = addUntappedCreature(name);
        ActivatedAbility grantedAbility = new ActivatedAbility(
                true, null, List.of(new AwardAnyColorManaEffect()),
                "{T}: Add one mana of any color.");
        lenient().when(gameQueryService.canActivateManaAbility(gd, permanent)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, permanent)).thenReturn(List.of());
        lenient().when(abilityActivationService.getEffectiveActivatedAbilities(gd, permanent))
                .thenReturn(List.of(grantedAbility));
        return permanent;
    }

    private Permanent addUntappedTapAnotherCreatureManaSource(String name) {
        Card card = createCreature(name, 1, 2, CardColor.GREEN);
        card.addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true),
                        new AwardAnyColorManaEffect()),
                "{T}, Tap an untapped creature you control: Add one mana of any color."));
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private Permanent addUntappedTapMultipleManaSource(String name) {
        Card card = createCreature(name, 1, 2, CardColor.GREEN);
        card.addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true),
                        new AwardAnyColorManaEffect()),
                "{T}, Tap an untapped creature you control: Add one mana of any color."));
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private static Card createChargeCounterManaArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        // Tap + remove a charge counter: add one mana of any color (like Sphere of the Suns)
        card.addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(new RemoveCounterFromSourceCost(1, CounterType.CHARGE), new AwardAnyColorManaEffect()),
                "{T}, Remove a charge counter: Add one mana of any color."));
        return card;
    }

    private Permanent addUntappedChargeCounterArtifact(String name, int chargeCounters) {
        Card card = createChargeCounterManaArtifact(name);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        perm.setCounterCount(CounterType.CHARGE, chargeCounters);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private Permanent addUntappedMinusCounterManaCreature(String name, int minusCounters) {
        Card card = createCreature(name, 3, 4, CardColor.GREEN);
        card.addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.MINUS_ONE_MINUS_ONE),
                        new AwardAnyColorManaEffect()),
                "{T}, Remove a -1/-1 counter: Add one mana of any color."));
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        perm.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, minusCounters);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private static Card createChargeCounterColorlessManaArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        // Tap, Sacrifice: Add {C} for each charge counter (like Shrine of Boundless Growth)
        card.addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(new SacrificeSelfCost(),
                        new AwardManaEffect(ManaColor.COLORLESS, new CountersOnSource(CounterType.CHARGE))),
                "{T}, Sacrifice: Add {C} for each charge counter."));
        return card;
    }

    private Permanent addUntappedChargeCounterColorlessManaArtifact(String name, int chargeCounters) {
        Card card = createChargeCounterColorlessManaArtifact(name);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        perm.setCounterCount(CounterType.CHARGE, chargeCounters);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private static Card createBrickCounterManaArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        // Pyramid of the Pantheon: the free-tap ability only works with three brick counters
        card.addActivatedAbility(new ActivatedAbility(
                true, "{2}",
                List.of(new AwardAnyColorManaEffect(), PutCountersEffect.onSelf(CounterType.BRICK)),
                "{2}, {T}: Add one mana of any color. Put a brick counter on this artifact."));
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new AwardAnyColorManaEffect(3)),
                "{T}: Add three mana of any one color. Activate only if there are three or more brick counters.")
                .withRequiredSourceCounters(CounterType.BRICK, 3));
        return card;
    }

    private Permanent addUntappedBrickCounterArtifact(String name, int brickCounters) {
        Card card = createBrickCounterManaArtifact(name);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        perm.setCounterCount(CounterType.BRICK, brickCounters);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private static Card createMetalcraftManaArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.addActivatedAbility(new ActivatedAbility(
                true, null, List.of(new AwardAnyColorManaEffect()),
                "Metalcraft — {T}: Add one mana of any color.",
                ActivationTimingRestriction.METALCRAFT));
        return card;
    }

    private Permanent addUntappedMetalcraftArtifact(String name) {
        Card card = createMetalcraftManaArtifact(name);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    private Permanent addUntappedDualLand(String name, ManaColor color1, ManaColor color2) {
        Card card = createDualLand(name, color1, color2);
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player1Id).add(perm);
        lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
        lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
        lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
        return perm;
    }

    // ── buildVirtualManaPool ────────────────────────────────────────

    @Nested
    @DisplayName("Query scopes")
    class QueryScopes {

        private final AtomicInteger scopeDepth = new AtomicInteger();
        private final List<Integer> depthsAtSourceChecks = new ArrayList<>();

        @BeforeEach
        void trackScopes() {
            lenient().doAnswer(invocation -> {
                scopeDepth.incrementAndGet();
                try {
                    return ((Supplier<?>) invocation.getArgument(1)).get();
                } finally {
                    scopeDepth.decrementAndGet();
                }
            }).when(gameQueryService).withQueryScope(any(), any());
            for (int i = 0; i < 3; i++) {
                Permanent land = addUntappedLand("Land " + i, ManaColor.GREEN);
                lenient().when(gameQueryService.isCreature(gd, land)).thenAnswer(invocation -> {
                    depthsAtSourceChecks.add(scopeDepth.get());
                    return false;
                });
            }
        }

        @Test
        @DisplayName("Checks every source of the virtual pool inside one shared query scope")
        void virtualPoolChecksSourcesInOneScope() {
            assertThat(manager.buildVirtualManaPool(gd, player1Id).get(ManaColor.GREEN)).isEqualTo(3);

            assertSourcesCheckedInOneScope();
        }

        @Test
        @DisplayName("Checks every source of the land-only pool inside one shared query scope")
        void landOnlyPoolChecksSourcesInOneScope() {
            assertThat(manager.buildLandOnlyVirtualManaPool(gd, player1Id).get(ManaColor.GREEN)).isEqualTo(3);

            assertSourcesCheckedInOneScope();
        }

        @Test
        @DisplayName("Checks every source of the safe pool inside one shared query scope")
        void safePoolChecksSourcesInOneScope() {
            assertThat(manager.buildSafeVirtualManaPool(gd, player1Id).get(ManaColor.GREEN)).isEqualTo(3);

            assertSourcesCheckedInOneScope();
        }

        private void assertSourcesCheckedInOneScope() {
            verify(gameQueryService).withQueryScope(eq(gd), any());
            assertThat(depthsAtSourceChecks).hasSize(3).containsOnly(1);
        }
    }

    @Nested
    @DisplayName("buildVirtualManaPool")
    class BuildVirtualManaPool {

        @Test
        @DisplayName("empty battlefield returns empty pool")
        void emptyBattlefield() {
            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes existing mana in pool")
        void includesExistingMana() {
            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 2);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
        }

        @Test
        @DisplayName("counts untapped basic land")
        void untappedBasicLand() {
            addUntappedLand(ManaColor.GREEN);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("skips tapped permanents")
        void skipsTapped() {
            addTappedLand(ManaColor.GREEN);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("skips summoning sick creature without haste")
        void skipsSummoningSickCreature() {
            Card card = createManaCreature("Llanowar Elves", ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(true);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.isSummoningSickForTapCost(gd, perm, player1Id)).thenReturn(true);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes summoning sick creature with haste")
        void includesSummoningSickWithHaste() {
            Card card = createManaCreature("Hasty Elf", ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(true);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.isSummoningSickForTapCost(gd, perm, player1Id)).thenReturn(false);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("skips permanent that cannot activate mana abilities")
        void skipsCannotActivateMana() {
            Card card = createLand("Frozen Land", ManaColor.BLUE);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(false);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("skips a source whose activated abilities are taxed")
        void skipsTaxedManaSource() {
            Permanent taxed = addUntappedDualLand("Taxed Land", ManaColor.RED, ManaColor.GREEN);
            denyActivation(taxed);

            // The engine demands the tax before the ability produces anything, so counting this
            // source would plan mana the AI can never actually produce.
            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes an untaxed source alongside a taxed one")
        void includesUntaxedManaSourceOnly() {
            Permanent taxed = addUntappedDualLand("Taxed Land", ManaColor.RED, ManaColor.GREEN);
            addUntappedDualLand("Free Land", ManaColor.BLUE, ManaColor.WHITE);
            denyActivation(taxed);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isZero();
            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
        }

        @Test
        @DisplayName("uses overridden mana color when present")
        void usesOverriddenColor() {
            Card card = createLand("Plains", ManaColor.WHITE);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            // Evil Presence changed Plains to produce Black
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of(ManaColor.BLACK));

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
            assertThat(pool.get(ManaColor.WHITE)).isZero();
        }

        @Test
        @DisplayName("counts creature mana separately for mana creatures")
        void tracksCreatureMana() {
            addUntappedCreature("Llanowar Elves", ManaColor.GREEN);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("land does not add creature mana")
        void landDoesNotAddCreatureMana() {
            addUntappedLand(ManaColor.GREEN);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN)).isZero();
        }

        /**
         * "Add one mana of any color" offers every color, so it can pay a colored pip of any of
         * them; booking it as colorless instead covered generic costs and no pip at all. The
         * over-count keeps the one tap worth one mana, and CR 105.4 keeps colorless out of the
         * five, so the source can never pay a {@code {C}} pip.
         */
        @Test
        @DisplayName("offers every color for AwardAnyColorManaEffect, worth one mana in total")
        void anyColorOffersEveryColor() {
            Card card = createAnyColorLand("City of Brass");
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
            // CR 105.4: colorless is not a color, so an any-color source cannot pay {C}.
            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotal()).as("one tap is still one mana").isEqualTo(1);
        }

        /**
         * Cavern of Souls' mana pays into the subtype-creature bucket, which an ordinary cost can
         * never draw from. Counting it as generic told the AI it could afford a spell it then had
         * no way to pay for, and the engine rejected the cast with the sources already tapped.
         */
        @Test
        @DisplayName("ignores chosen-subtype any-color mana — its mana is spend-restricted")
        void chosenSubtypeManaIsNotCounted() {
            Card card = new Card();
            card.setName("Pillar of Origins");
            card.setType(CardType.ARTIFACT);
            card.addActivatedAbility(new ActivatedAbility(true, null, List.of(new AwardAnyColorManaEffect(1, ManaSpendRestriction.CHOSEN_SUBTYPE_CREATURE)), "{T}: Add one mana of any color."));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("dual land adds both colors with flexible overcount")
        void dualLandAddsFlexibleOvercount() {
            addUntappedDualLand("Rootbound Crag", ManaColor.RED, ManaColor.GREEN);

            VirtualManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getFlexibleOvercount()).isEqualTo(1);
        }

        @Test
        @DisplayName("multiple lands accumulate correctly")
        void multipleLands() {
            addUntappedLand("Forest", ManaColor.GREEN);
            addUntappedLand("Mountain", ManaColor.RED);
            addUntappedLand("Forest 2", ManaColor.GREEN);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("combines existing pool mana with battlefield mana")
        void combinesExistingAndBattlefield() {
            gd.playerManaPools.get(player1Id).add(ManaColor.BLUE, 1);
            addUntappedLand(ManaColor.BLUE);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(2);
        }

        @Test
        @DisplayName("pain land with three abilities adds overcount of 2")
        void painLandThreeAbilities() {
            Card card = createPainLand("Karplusan Forest", ManaColor.RED, ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            VirtualManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            // 3 abilities, so flexible overcount = 3 - 1 = 2
            assertThat(pool.getFlexibleOvercount()).isEqualTo(2);
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("dual land cannot pay both colored costs from a single tap")
        void dualLandCannotPayBothColors() {
            addUntappedDualLand("Rootbound Crag", ManaColor.RED, ManaColor.GREEN);

            VirtualManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            // Either color individually can be paid
            assertThat(new com.github.laxika.magicalvibes.model.ManaCost("{R}").canPay(pool)).isTrue();
            assertThat(new com.github.laxika.magicalvibes.model.ManaCost("{G}").canPay(pool)).isTrue();
            // But not {R}{G} — one tap can only produce one color
            assertThat(new com.github.laxika.magicalvibes.model.ManaCost("{R}{G}").canPay(pool)).isFalse();
        }

        @Test
        @DisplayName("two duals can pay both colors with getTotal respecting each tap")
        void twoDualsCanPayBothColors() {
            addUntappedDualLand("Crag 1", ManaColor.RED, ManaColor.GREEN);
            addUntappedDualLand("Crag 2", ManaColor.RED, ManaColor.GREEN);

            VirtualManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            // Each dual adds 2 raw but overcounts by 1 — effective total = 2 (one per tap)
            assertThat(pool.getTotal()).isEqualTo(2);
            assertThat(new com.github.laxika.magicalvibes.model.ManaCost("{R}{G}").canPay(pool)).isTrue();
            // Still can't pay three colored mana though
            assertThat(new com.github.laxika.magicalvibes.model.ManaCost("{R}{R}{G}").canPay(pool)).isFalse();
        }

        @Test
        @DisplayName("per-color overcount zero for duals and pain lands (each ability is distinct color)")
        void perColorOvercountZeroForDistinctColors() {
            addUntappedDualLand("Shivan Reef Lite", ManaColor.BLUE, ManaColor.RED);

            VirtualManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getPerColorOvercount(ManaColor.BLUE)).isZero();
            assertThat(pool.getPerColorOvercount(ManaColor.RED)).isZero();
        }

        @Test
        @DisplayName("per-color overcount tracks same-color inflation from multi-ability source")
        void perColorOvercountForSameColorAbilities() {
            // Hypothetical source with two abilities that both add Red.
            // Since the source only taps once, per-color overcount for Red should be 1
            // (2 red added, max from any one ability = 1).
            Card card = new Card();
            card.setName("Hypothetical Red Producer");
            card.setType(CardType.LAND);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.RED)), "Add R (a)"));
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.RED)), "Add R (b)"));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            VirtualManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getPerColorOvercount(ManaColor.RED)).isEqualTo(1);
            // Effective RED = 2 added - 1 overcount = 1
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(1);
            // Cannot pay {R}{R} because the source only taps once
            assertThat(new com.github.laxika.magicalvibes.model.ManaCost("{R}{R}").canPay(pool)).isFalse();
        }

        @Test
        @DisplayName("copies existing creature mana from current pool")
        void copiesExistingCreatureMana() {
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("overridden color on creature adds creature mana")
        void overriddenColorOnCreatureAddsCreatureMana() {
            Card card = createManaCreature("Dryad Arbor", ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of(ManaColor.BLACK));

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.BLACK)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isZero();
        }

        @Test
        @DisplayName("AwardAnyColorManaEffect on creature tracks creature mana")
        void anyColorOnCreatureTracksCreatureMana() {
            Card card = createCreature("Exotic Bird", 0, 1, CardColor.GREEN);
            card.addActivatedAbility(ManaAbilities.tapForAnyColor());
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.CREATURE)).as("one tap is still one mana").isEqualTo(1);
        }

        @Test
        @DisplayName("null battlefield returns pool based on existing mana only")
        void nullBattlefield() {
            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 3);
            gd.playerBattlefields.remove(player1Id);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(3);
            assertThat(pool.getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("activated ability with AwardAnyColorManaEffect offers every color")
        void activatedAbilityAnyColorOffersEveryColor() {
            Card card = new Card();
            card.setName("Exotic Orchard");
            card.setType(CardType.LAND);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardAnyColorManaEffect()), "Add any"));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotal()).as("one tap is still one mana").isEqualTo(1);
        }

        @Test
        @DisplayName("creature with activated AwardAnyColorManaEffect tracks creature mana")
        void creatureActivatedAnyColorTracksCreatureMana() {
            Card card = createCreature("Mana Bird", 0, 1, CardColor.BLUE);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardAnyColorManaEffect()), "Add any"));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.CREATURE)).as("one tap is still one mana").isEqualTo(1);
        }

        @Test
        @DisplayName("creature with activated mana ability tracks creature mana")
        void creatureWithActivatedAbilityTracksCreatureMana() {
            Card card = createCreature("Vessel of Volatility", 0, 1, CardColor.RED);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.RED, 2)), "Add RR"));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.RED)).isEqualTo(2);
        }

        @Test
        @DisplayName("includes charge counter mana ability when permanent has enough counters")
        void includesChargeCounterAbilityWithCounters() {
            addUntappedChargeCounterArtifact("Sphere of the Suns", 3);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("excludes charge counter mana ability when permanent has zero counters")
        void excludesChargeCounterAbilityWithZeroCounters() {
            denyActivation(addUntappedChargeCounterArtifact("Sphere of the Suns", 0));

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("charge counter artifact with exactly 1 counter is included")
        void chargeCounterArtifactWithExactlyOneCounter() {
            addUntappedChargeCounterArtifact("Sphere of the Suns", 1);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("mix of lands and depleted charge counter artifact only counts lands")
        void mixOfLandsAndDepletedArtifact() {
            addUntappedLand("Forest", ManaColor.GREEN);
            denyActivation(addUntappedChargeCounterArtifact("Sphere of the Suns", 0));
            addUntappedLand("Mountain", ManaColor.RED);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("excludes a counter-gated mana ability while the source lacks the counters")
        void excludesCounterGatedAbilityWithoutCounters() {
            denyActivation(addUntappedBrickCounterArtifact("Pyramid of the Pantheon", 0));

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes a counter-gated mana ability once the source has the counters")
        void includesCounterGatedAbilityWithCounters() {
            addUntappedBrickCounterArtifact("Pyramid of the Pantheon", 3);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(3);
            assertThat(pool.getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("includes colorless mana per charge counter ability with counters")
        void includesColorlessManaPerChargeCounterWithCounters() {
            addUntappedChargeCounterColorlessManaArtifact("Shrine of Boundless Growth", 3);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(3);
        }

        @Test
        @DisplayName("excludes colorless mana per charge counter ability with zero counters")
        void excludesColorlessManaPerChargeCounterWithZeroCounters() {
            denyActivation(addUntappedChargeCounterColorlessManaArtifact("Shrine of Boundless Growth", 0));

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("colorless mana per charge counter combines with land mana")
        void colorlessManaPerChargeCounterCombinesWithLands() {
            addUntappedLand("Forest", ManaColor.GREEN);
            addUntappedChargeCounterColorlessManaArtifact("Shrine of Boundless Growth", 2);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("excludes Metalcraft mana ability when player controls fewer than 3 artifacts")
        void excludesMetalcraftAbilityWithoutEnoughArtifacts() {
            denyActivation(addUntappedMetalcraftArtifact("Mox Opal"));

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes Metalcraft mana ability when player controls 3 or more artifacts")
        void includesMetalcraftAbilityWithEnoughArtifacts() {
            addUntappedMetalcraftArtifact("Mox Opal");

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("mix of lands and Metalcraft artifact without Metalcraft only counts lands")
        void mixOfLandsAndMetalcraftArtifactWithoutMetalcraft() {
            addUntappedLand("Forest", ManaColor.GREEN);
            denyActivation(addUntappedMetalcraftArtifact("Mox Opal"));
            addUntappedLand("Mountain", ManaColor.RED);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("Metalcraft artifact with Metalcraft met adds mana alongside lands")
        void metalcraftArtifactWithMetalcraftMetAddsAlongsideLands() {
            addUntappedLand("Forest", ManaColor.GREEN);
            addUntappedMetalcraftArtifact("Mox Opal");

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            // The Forest's {G} plus the Mox, which is offered as {G} too — and as every other color.
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("excludes Morbid mana ability when no creature died this turn")
        void excludesMorbidAbilityWithoutCreatureDeath() {
            Card card = new Card();
            card.setName("Morbid Rock");
            card.setType(CardType.ARTIFACT);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.BLACK)),
                    "Morbid — {T}: Add {B}.",
                    ActivationTimingRestriction.MORBID));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
            denyActivation(perm);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes Morbid mana ability when a creature died this turn")
        void includesMorbidAbilityWithCreatureDeath() {
            Card card = new Card();
            card.setName("Morbid Rock");
            card.setType(CardType.ARTIFACT);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.BLACK)),
                    "Morbid — {T}: Add {B}.",
                    ActivationTimingRestriction.MORBID));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
        }

        @Test
        @DisplayName("excludes sorcery-speed mana ability during opponent's turn")
        void excludesSorcerySpeedAbilityDuringOpponentTurn() {
            UUID opponentId = UUID.randomUUID();
            Card card = new Card();
            card.setName("Sorcery Land");
            card.setType(CardType.LAND);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.RED)),
                    "{T}: Add {R}. Activate only as a sorcery.",
                    ActivationTimingRestriction.SORCERY_SPEED));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
            gd.activePlayerId = opponentId;
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;
            denyActivation(perm);

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes sorcery-speed mana ability during own main phase with empty stack")
        void includesSorcerySpeedAbilityDuringOwnMainPhase() {
            Card card = new Card();
            card.setName("Sorcery Land");
            card.setType(CardType.LAND);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.RED)),
                    "{T}: Add {R}. Activate only as a sorcery.",
                    ActivationTimingRestriction.SORCERY_SPEED));
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
            gd.activePlayerId = player1Id;
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;

            ManaPool pool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("buildSafeVirtualManaPool")
    class BuildSafeVirtualManaPool {

        /**
         * The safe pool exists to plan attacks without opening a mana-color prompt during attacker
         * declaration, so every source that would ask for a color is left out.
         */
        @Test
        @DisplayName("excludes an any-color land, which would prompt for a color")
        void excludesAnyColorLand() {
            Card card = createAnyColorLand("City of Brass");
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());

            assertThat(manager.buildSafeVirtualManaPool(gd, player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("still counts a plain land, which needs no choice")
        void includesPlainLand() {
            addUntappedLand("Forest", ManaColor.GREEN);

            VirtualManaPool pool = manager.buildSafeVirtualManaPool(gd, player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("excludes a land whose attached mana aura would prompt for a color")
        void excludesLandWithAttachedManaChoiceTrigger() {
            Permanent island = addUntappedLand("Island", ManaColor.BLUE);
            attachManaChoiceAura(island);

            assertThat(manager.buildSafeVirtualManaPool(gd, player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("excludes a creature whose granted mana ability would prompt for a color")
        void excludesCreatureWithGrantedManaChoiceAbility() {
            addUntappedCreatureWithGrantedAnyColorManaAbility("Bat");

            assertThat(manager.buildSafeVirtualManaPool(gd, player1Id).getTotal()).isZero();
        }
    }

    // ── isFreeTapManaAbility ────────────────────────────────────────

    @Nested
    @DisplayName("isFreeTapManaAbility")
    class IsFreeTapManaAbility {

        @Test
        @DisplayName("tap + no mana cost + produces mana = true")
        void freeTapManaAbility() {
            ActivatedAbility ability = new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.GREEN)), "Add G");
            assertThat(AiManaManager.isFreeTapManaAbility(ability)).isTrue();
        }

        @Test
        @DisplayName("tap + has mana cost = false")
        void tapWithManaCost() {
            ActivatedAbility ability = new ActivatedAbility(
                    true, "{1}", List.of(new AwardManaEffect(ManaColor.GREEN)), "Add G");
            assertThat(AiManaManager.isFreeTapManaAbility(ability)).isFalse();
        }

        @Test
        @DisplayName("no tap + no mana cost = false")
        void noTapNoCost() {
            ActivatedAbility ability = new ActivatedAbility(
                    false, null, List.of(new AwardManaEffect(ManaColor.GREEN)), "Add G");
            assertThat(AiManaManager.isFreeTapManaAbility(ability)).isFalse();
        }

        @Test
        @DisplayName("tap + no mana cost + no mana effect = false")
        void tapNoCostNoManaEffect() {
            ActivatedAbility ability = new ActivatedAbility(
                    true, null, List.of(DealDamageEffect.to(Subjects.you(), 1)), "Ouch");
            assertThat(AiManaManager.isFreeTapManaAbility(ability)).isFalse();
        }

        @Test
        @DisplayName("AwardAnyColorManaEffect is recognized as mana producing")
        void anyColorManaAbility() {
            ActivatedAbility ability = new ActivatedAbility(
                    true, null, List.of(new AwardAnyColorManaEffect()), "Add any");
            assertThat(AiManaManager.isFreeTapManaAbility(ability)).isTrue();
        }

        @Test
        @DisplayName("targeted mana-producing ability is not a mana ability")
        void targetedManaProducingAbility() {
            ActivatedAbility ability = new ActivatedAbility(
                    true, null,
                    List.of(new AwardManaEffect(ManaColor.BLACK),
                            new TargetPlayerGainsControlOfSourceCreatureEffect()),
                    "Add B. Target opponent gains control of this creature.");

            assertThat(AiManaManager.isFreeTapManaAbility(ability)).isFalse();
        }
    }

    // ── tapLandsForCost ─────────────────────────────────────────────

    @Nested
    @DisplayName("tapLandsForCost")
    class TapLandsForCost {

        @Test
        @DisplayName("does not count a mana creature both as a source and as another source's tap cost")
        void doesNotDoubleCountCreatureNeededForManaAbilityTapCost() {
            addUntappedTapAnotherCreatureManaSource("Jaspera Sentinel");
            addUntappedCreature("Druid of the Cowl", ManaColor.GREEN);
            addUntappedLand("Forest 1", ManaColor.GREEN);
            addUntappedLand("Forest 2", ManaColor.GREEN);
            addUntappedLand("Swamp", ManaColor.BLACK);

            boolean payable = manager.canPayCost(
                    gd, player1Id, "{3}{G}{G}", 0, false, Set.of(), CAST);

            assertThat(payable).isFalse();
        }

        @Test
        @DisplayName("counts tap-cost mana when a separate untapped creature can pay the cost")
        void countsTapCostManaWithSeparateUntappedCreature() {
            addUntappedTapAnotherCreatureManaSource("Jaspera Sentinel");
            addUntappedCreature("Druid of the Cowl", ManaColor.GREEN);
            addUntappedCreature("Bear");
            addUntappedLand("Forest 1", ManaColor.GREEN);
            addUntappedLand("Forest 2", ManaColor.GREEN);
            addUntappedLand("Swamp", ManaColor.BLACK);

            boolean payable = manager.canPayCost(
                    gd, player1Id, "{3}{G}{G}", 0, false, Set.of(), CAST);

            assertThat(payable).isTrue();
        }

        @Test
        @DisplayName("judges floating restricted mana by what the payment is for")
        void judgesRestrictedManaByWhatIsPaidFor() {
            new ManaRestriction.Spells().applyTo(gd.playerManaPools.get(player1Id), ManaColor.RED, 1);

            assertThat(manager.canPayCost(gd, player1Id, "{R}", 0, false, Set.of(), CAST)).isTrue();
            assertThat(manager.canPayCost(gd, player1Id, "{R}", 0, false, Set.of(),
                    new ManaPaidFor.ResolutionCost())).isFalse();
        }

        @Test
        @DisplayName("reserves creatures required by multi-permanent mana ability tap costs")
        void reservesCreatureForMultiPermanentManaAbilityTapCost() {
            addUntappedTapMultipleManaSource("Citanul Stalwart");
            addUntappedCreature("Druid of the Cowl", ManaColor.GREEN);
            addUntappedLand("Forest 1", ManaColor.GREEN);
            addUntappedLand("Forest 2", ManaColor.GREEN);
            addUntappedLand("Swamp", ManaColor.BLACK);

            boolean payable = manager.canPayCost(
                    gd, player1Id, "{3}{G}{G}", 0, false, Set.of(), CAST);

            assertThat(payable).isFalse();
        }

        /**
         * Naked Singularity / Reality Twist / Infernal Darkness replace the type of mana a land
         * produces. The payment planner must plan against the replaced colors — planning from the
         * printed ones taps lands that deliver a color the cost can't use, and the engine then
         * rejects the cast with the lands already spent.
         */
        @Nested
        @DisplayName("land mana type replacement")
        class LandManaTypeReplacement {

            @Test
            @DisplayName("taps the land whose twisted color pays the cost, not the printed one")
            void tapsTwistedColorSource() {
                Permanent swamp = addUntappedLand("Swamp", ManaColor.BLACK);
                Permanent mountain = addUntappedLand("Mountain", ManaColor.RED);
                // Naked Singularity: Swamps produce {W}, Mountains produce {U}.
                when(gameQueryService.twistedLandManaColors(gd, swamp)).thenReturn(Set.of(ManaColor.WHITE));
                when(gameQueryService.twistedLandManaColors(gd, mountain)).thenReturn(Set.of(ManaColor.BLUE));

                AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
                manager.tapLandsForCost(gd, player1Id, "{U}", 0, action, CAST);

                verify(action).tap(1, 0);
                verify(action, never()).tap(eq(0), any());
            }

            @Test
            @DisplayName("spends only the lands the twisted cost needs")
            void doesNotOverTapUnderATwist() {
                Permanent swamp = addUntappedLand("Swamp", ManaColor.BLACK);
                Permanent firstMountain = addUntappedLand("Mountain", ManaColor.RED);
                Permanent secondMountain = addUntappedLand("Mountain", ManaColor.RED);
                when(gameQueryService.twistedLandManaColors(gd, swamp)).thenReturn(Set.of(ManaColor.WHITE));
                lenient().when(gameQueryService.twistedLandManaColors(gd, firstMountain)).thenReturn(Set.of(ManaColor.BLUE));
                lenient().when(gameQueryService.twistedLandManaColors(gd, secondMountain)).thenReturn(Set.of(ManaColor.BLUE));

                // Tapping delivers the twisted colors, exactly as the engine would.
                AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) ->
                        gd.playerManaPools.get(player1Id).add(permanentIndex == 0 ? ManaColor.WHITE : ManaColor.BLUE, 1);
                manager.tapLandsForCost(gd, player1Id, "{W}", 0, action, CAST);

                assertThat(gd.playerManaPools.get(player1Id).get(ManaColor.WHITE)).isEqualTo(1);
                assertThat(gd.playerManaPools.get(player1Id).get(ManaColor.BLUE)).isZero();
            }

            @Test
            @DisplayName("a land under a fixed-color replacement pays only that color")
            void fixedColorReplacementDrivesThePlan() {
                Permanent forest = addUntappedLand("Forest", ManaColor.GREEN);
                Permanent plains = addUntappedLand("Plains", ManaColor.WHITE);
                // Infernal Darkness: every land produces {B} instead of any other type.
                when(gameQueryService.fixedLandManaColor(gd, forest)).thenReturn(ManaColor.BLACK);
                lenient().when(gameQueryService.fixedLandManaColor(gd, plains)).thenReturn(ManaColor.BLACK);

                AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
                manager.tapLandsForCost(gd, player1Id, "{B}", 0, action, CAST);

                verify(action).tap(0, 0);
                verify(action, never()).tap(eq(1), any());
            }

            @Test
            @DisplayName("virtual pool and payment plan agree under a twist")
            void virtualPoolMatchesPlan() {
                Permanent swamp = addUntappedLand("Swamp", ManaColor.BLACK);
                when(gameQueryService.twistedLandManaColors(gd, swamp)).thenReturn(Set.of(ManaColor.WHITE));

                VirtualManaPool virtual = manager.buildVirtualManaPool(gd, player1Id);

                assertThat(virtual.get(ManaColor.BLACK)).isZero();
                assertThat(virtual.get(ManaColor.WHITE)).isEqualTo(1);
            }

            @Test
            @DisplayName("taps an unaffected land instead of an older land with a temporary basic type")
            void temporaryBasicLandTypeDrivesThePlan() {
                Permanent olderPlains = addUntappedLand("Plains", ManaColor.WHITE);
                addUntappedLand("Plains", ManaColor.WHITE);
                when(gameQueryService.getOverriddenLandManaColors(gd, olderPlains))
                        .thenReturn(List.of(ManaColor.BLUE));

                AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
                manager.tapLandsForCost(gd, player1Id, "{W}", 0, action, CAST);

                verify(action).tap(1, 0);
                verify(action, never()).tap(eq(0), any());
            }

            @Test
            @DisplayName("a temporary basic land type replaces a printed multi-mana ability")
            void temporaryBasicLandTypeProducesOneManaThroughTheBasicLandTapPath() {
                Card card = new Card();
                card.setName("Two-Mana Land");
                card.setType(CardType.LAND);
                card.addActivatedAbility(new ActivatedAbility(
                        true, null, List.of(new AwardManaEffect(ManaColor.WHITE, 2)), "Add {W}{W}"));
                Permanent changedLand = new Permanent(card);
                changedLand.setSummoningSick(false);
                gd.playerBattlefields.get(player1Id).add(changedLand);
                lenient().when(gameQueryService.isCreature(gd, changedLand)).thenReturn(false);
                lenient().when(gameQueryService.canActivateManaAbility(gd, changedLand)).thenReturn(true);
                when(gameQueryService.getOverriddenLandManaColors(gd, changedLand))
                        .thenReturn(List.of(ManaColor.BLUE));
                addUntappedLand("Island", ManaColor.BLUE);

                AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) ->
                        gd.playerManaPools.get(player1Id).add(ManaColor.BLUE);
                manager.tapLandsForCost(gd, player1Id, "{U}{U}", 0, action, CAST);

                assertThat(gd.playerManaPools.get(player1Id).get(ManaColor.BLUE)).isEqualTo(2);
            }
        }

        @Test
        @DisplayName("does not tap if pool already covers cost")
        void alreadyHasEnoughMana() {
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 3);
            addUntappedLand(ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForCost(gd, player1Id, "{1}{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("never taps a source whose only free mana ability is gated behind counters it lacks")
        void skipsCounterGatedManaSource() {
            addUntappedLand("Swamp", ManaColor.BLACK);
            denyActivation(addUntappedBrickCounterArtifact("Pyramid of the Pantheon", 0));

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForCost(gd, player1Id, "{4}{B}", 0, action, CAST);

            verify(action).tap(0, 0);
            verify(action, never()).tap(eq(1), any());
        }

        @Test
        @DisplayName("taps a counter-gated mana source once it has the counters")
        void tapsCounterGatedManaSourceWithCounters() {
            addUntappedLand("Swamp", ManaColor.BLACK);
            addUntappedBrickCounterArtifact("Pyramid of the Pantheon", 3);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForCost(gd, player1Id, "{4}{B}", 0, action, CAST);

            verify(action).tap(1, 1);
        }

        @Test
        @DisplayName("taps lands until cost is met")
        void tapsLandsUntilCostMet() {
            addUntappedLand("Forest", ManaColor.GREEN);

            // Simulate mana being added after tap
            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
            };

            manager.tapLandsForCost(gd, player1Id, "{G}", 0, action, CAST);
            assertThat(gd.playerManaPools.get(player1Id).get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("stops tapping once a tap opens a new prompt, even one of the same kind as the payment's")
        void stopsWhenATapOpensANewPromptOfTheSameKind() {
            addUntappedLand("Island 1", ManaColor.BLUE);
            addUntappedLand("Island 2", ManaColor.BLUE);
            gd.interaction.beginInteraction(new PendingInteraction.MayAbilityChoice(player1Id, GameText.plain("Pay {U}{U}?"), "{U}{U}"));
            List<Integer> tappedIndices = new ArrayList<>();

            // The first tap's triggered mana ability asks its own "may" ahead of the payment prompt.
            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                tappedIndices.add(permanentIndex);
                gd.playerManaPools.get(player1Id).add(ManaColor.BLUE, 1);
                gd.interaction.beginInteractionAhead(
                        new PendingInteraction.MayAbilityChoice(player1Id, GameText.plain("Add an additional {U}?"), null));
            };
            manager.tapLandsForCost(gd, player1Id, "{U}{U}", 0, action, CAST);

            assertThat(tappedIndices).hasSize(1);
        }

        @Test
        @DisplayName("keeps tapping while the payment prompt it started under stays open")
        void keepsTappingUnderTheSamePaymentPrompt() {
            addUntappedLand("Island 1", ManaColor.BLUE);
            addUntappedLand("Island 2", ManaColor.BLUE);
            gd.interaction.beginInteraction(new PendingInteraction.MayAbilityChoice(player1Id, GameText.plain("Pay {U}{U}?"), "{U}{U}"));

            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) ->
                    gd.playerManaPools.get(player1Id).add(ManaColor.BLUE, 1);
            manager.tapLandsForCost(gd, player1Id, "{U}{U}", 0, action, CAST);

            assertThat(gd.playerManaPools.get(player1Id).get(ManaColor.BLUE)).isEqualTo(2);
        }

        @Test
        @DisplayName("does not plan with a dynamic mana source that currently produces zero")
        void skipsDynamicManaSourceThatCurrentlyProducesZero() {
            Card sourceCard = createCreature("Hand-counting mana creature", 2, 2, CardColor.GREEN);
            sourceCard.addActivatedAbility(new ActivatedAbility(
                    true,
                    null,
                    List.of(new AwardManaEffect(
                            ManaColor.GREEN,
                            new MatchingCardsInHand(CountScope.CONTROLLER, new CardAllOfPredicate(List.of(
                                    new CardTypePredicate(CardType.CREATURE),
                                    new CardPowerAtLeastPredicate(5)))))),
                    "{T}: Add {G} for each qualifying card in your hand."));
            Permanent emptySource = new Permanent(sourceCard);
            emptySource.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(emptySource);
            when(gameQueryService.isCreature(gd, emptySource)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, emptySource)).thenReturn(true);
            Permanent forest = addUntappedLand("Forest", ManaColor.GREEN);
            List<Integer> tappedIndices = new ArrayList<>();

            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                tappedIndices.add(permanentIndex);
                if (permanentIndex == gd.playerBattlefields.get(player1Id).indexOf(forest)) {
                    gd.playerManaPools.get(player1Id).add(ManaColor.GREEN);
                }
            };

            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, CAST);

            assertThat(tappedIndices)
                    .containsExactly(gd.playerBattlefields.get(player1Id).indexOf(forest))
                    .doesNotContain(gd.playerBattlefields.get(player1Id).indexOf(emptySource));
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("taps for a tax on an ability with no printed mana cost")
        void tapsForTaxOnAbilityWithoutManaCost() {
            addUntappedLand("Forest", ManaColor.GREEN);
            addUntappedLand("Plains", ManaColor.WHITE);

            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) ->
                    gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);

            manager.tapSourcesForAbilityCost(gd, player1Id, null, 2, action, null, CAST);

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("never taps the excluded permanent (a {T}-ability's own source)")
        void excludedPermanentIsNeverTapped() {
            Permanent source = addUntappedLand("Conqueror's Foothold", ManaColor.COLORLESS);
            addUntappedLand("Forest", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
            };

            manager.tapLandsForCost(gd, player1Id, "{2}", 0, action, false, source.getId(), CAST);

            // Only the forest could be tapped; the excluded source is skipped even though
            // the cost is not fully met
            assertThat(gd.playerManaPools.get(player1Id).get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("skips tapped permanents")
        void skipsTappedPermanents() {
            addTappedLand(ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("skips summoning sick creatures without haste")
        void skipsSummoningSickCreatures() {
            Card card = createManaCreature("Elves", ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(true);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
            when(gameQueryService.isSummoningSickForTapCost(gd, perm, player1Id)).thenReturn(true);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("taps a basic land through the index of its mana ability")
        void tapsBasicLandThroughItsManaAbilityIndex() {
            addUntappedLand("Forest", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            // Simulate the mana being added so cost is met
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
                return null;
            }).when(action).tap(eq(0), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action).tap(0, 0);
        }

        @Test
        @DisplayName("uses abilityIndex for activated mana abilities (dual land)")
        void usesAbilityIndexForActivatedAbilities() {
            addUntappedDualLand("Rootbound Crag", ManaColor.RED, ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            // Simulate the mana being added so cost is met
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(eq(0), any(Integer.class));

            manager.tapLandsForCost(gd, player1Id, "{R}", 0, action, CAST);

            // Should use ability index 0 (red) since we need red mana
            verify(action).tap(eq(0), eq(0));
        }

        @Test
        @DisplayName("handles null battlefield gracefully")
        void handlesNullBattlefield() {
            gd.playerBattlefields.remove(player1Id);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("pain land prefers painless colorless when only generic cost needed")
        void painLandPrefersColorlessForGenericCost() {
            Card card = createPainLand("Karplusan Forest", ManaColor.RED, ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);
                return null;
            }).when(action).tap(eq(0), any(Integer.class));

            // Cost is {1} — only generic, so painless colorless (index 0) should be preferred
            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, CAST);

            verify(action).tap(0, 0); // ability index 0 = colorless (no pain)
        }

        @Test
        @DisplayName("controller-damage capability orders a painless source before concrete and custom pain sources")
        void controllerDamageCapabilityDefersPainSource() {
            Card concretePainLand = new Card();
            concretePainLand.setName("Concrete Pain Land");
            concretePainLand.setType(CardType.LAND);
            concretePainLand.addActivatedAbility(new ActivatedAbility(
                    true,
                    null,
                    List.of(
                            new AwardManaEffect(ManaColor.COLORLESS),
                            DealDamageEffect.to(Subjects.you(), 1)),
                    "{T}: Add {C}. This land deals 1 damage to you."));
            Permanent concretePainPermanent = new Permanent(concretePainLand);
            concretePainPermanent.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(concretePainPermanent);

            Card customPainLand = new Card();
            customPainLand.setName("Capability Pain Land");
            customPainLand.setType(CardType.LAND);
            customPainLand.addActivatedAbility(new ActivatedAbility(
                    true,
                    null,
                    List.of(
                            new AwardManaEffect(ManaColor.COLORLESS),
                            new ControllerDamageEffect(new Fixed(1))),
                    "{T}: Add {C}. This land deals 1 damage to you."));
            Permanent customPainPermanent = new Permanent(customPainLand);
            customPainPermanent.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(customPainPermanent);

            Permanent painlessPermanent = addUntappedLand("Painless Land", ManaColor.COLORLESS);
            lenient().when(gameQueryService.isCreature(gd, concretePainPermanent)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, concretePainPermanent)).thenReturn(true);
            lenient().when(gameQueryService.isCreature(gd, customPainPermanent)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, customPainPermanent)).thenReturn(true);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);
                return null;
            }).when(action).tap(any(int.class), any());

            manager.tapLandsForCost(gd, player1Id, "{3}", 0, action, CAST);

            var ordered = inOrder(action);
            ordered.verify(action).tap(
                    gd.playerBattlefields.get(player1Id).indexOf(painlessPermanent), 0);
            ordered.verify(action).tap(
                    gd.playerBattlefields.get(player1Id).indexOf(concretePainPermanent), 0);
            ordered.verify(action).tap(
                    gd.playerBattlefields.get(player1Id).indexOf(customPainPermanent), 0);
        }

        @Test
        @DisplayName("pain land prefers painful needed color over painless colorless for colored cost")
        void painLandPrefersNeededColorOverColorless() {
            Card card = createPainLand("Karplusan Forest", ManaColor.RED, ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(eq(0), any(Integer.class));

            // Cost is {R} — needs red, so painful red (index 1) should be preferred over painless colorless
            manager.tapLandsForCost(gd, player1Id, "{R}", 0, action, CAST);

            verify(action).tap(0, 1); // ability index 1 = red (with pain, but needed)
        }

        @Test
        @DisplayName("respects costModifier")
        void respectsCostModifier() {
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
            gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            // Cost is {2}{G} but modifier is -1, so effective cost is {1}{G} = 2 total
            // We have 1G + 1C = 2 total, which should be enough
            manager.tapLandsForCost(gd, player1Id, "{2}{G}", -1, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("stops tapping when awaiting input is triggered by a mana ability")
        void stopsWhenAwaitingInput() {
            // Two lands: first tap triggers a color choice (sets awaiting input),
            // second land should NOT be tapped
            addUntappedLand("Forest 1", ManaColor.GREEN);
            addUntappedLand("Forest 2", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            // First tap simulates a mana ability that triggers awaiting input (e.g. Drover of the Mighty)
            lenient().doAnswer(invocation -> {
                gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(null, null, null, null, java.util.List.of(), "Choose a color."));
                return null;
            }).when(action).tap(eq(0), any());

            manager.tapLandsForCost(gd, player1Id, "{1}{G}", 0, action, CAST);

            verify(action).tap(eq(0), any());
            verify(action, never()).tap(eq(1), any());
        }

        @Test
        @DisplayName("continues tapping when ATTACKER_DECLARATION is already set (attack tax payment)")
        void continuesTappingDuringAttackerDeclaration() {
            // Simulate the attack tax scenario: game is already awaiting ATTACKER_DECLARATION
            // and the AI needs to tap multiple lands to pay the tax.
            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

            addUntappedLand("Island 1", ManaColor.BLUE);
            addUntappedLand("Island 2", ManaColor.BLUE);
            addUntappedLand("Island 3", ManaColor.BLUE);
            addUntappedLand("Island 4", ManaColor.BLUE);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.BLUE, 1);
                return null;
            }).when(action).tap(any(int.class), any());

            manager.tapLandsForCost(gd, player1Id, "{4}", 0, action, CAST);

            // All 4 lands should be tapped to pay the {4} cost
            verify(action).tap(eq(0), any());
            verify(action).tap(eq(1), any());
            verify(action).tap(eq(2), any());
            verify(action).tap(eq(3), any());
        }

        @Test
        @DisplayName("stops tapping when awaiting input changes during ATTACKER_DECLARATION")
        void stopsWhenAwaitingInputChangesDuringAttackerDeclaration() {
            // Game is already awaiting ATTACKER_DECLARATION, but a mana ability
            // triggers a COLOR_CHOICE — should bail out.
            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

            addUntappedLand("Land 1", ManaColor.BLUE);
            addUntappedLand("Land 2", ManaColor.BLUE);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(null, null, null, null, java.util.List.of(), "Choose a color."));
                return null;
            }).when(action).tap(eq(0), any());

            manager.tapLandsForCost(gd, player1Id, "{2}", 0, action, CAST);

            verify(action).tap(eq(0), any());
            verify(action, never()).tap(eq(1), any());
        }

        @Test
        @DisplayName("skips Fellwar Stone when paying an attack tax")
        void skipsFellwarStoneDuringAttackTaxPayment() {
            addUntappedLand("Plains", ManaColor.WHITE);

            Permanent fellwarStone = new Permanent(new FellwarStone());
            fellwarStone.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(fellwarStone);
            lenient().when(gameQueryService.isCreature(gd, fellwarStone)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, fellwarStone)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, fellwarStone)).thenReturn(List.of());

            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1Id));
            List<Integer> tappedIndices = new ArrayList<>();
            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                tappedIndices.add(permanentIndex);
                if (permanentIndex == 0) {
                    gd.playerManaPools.get(player1Id).add(ManaColor.WHITE);
                } else {
                    gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(
                            player1Id, null, null, null, List.of("WHITE", "BLUE"), "Choose a color."));
                }
            };

            manager.tapLandsForCost(gd, player1Id, "{2}", 0, action, true, CAST);

            assertThat(tappedIndices).containsExactly(0);
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.AttackerDeclaration.class);
        }

        @Test
        @DisplayName("skips fixed multi-color mana abilities when paying an attack tax")
        void skipsFixedMultiColorManaAbilityDuringAttackTaxPayment() {
            Permanent plains = addUntappedLand("Plains", ManaColor.WHITE);
            Card cluestone = new Card();
            cluestone.setName("Fixed Color Mana Source");
            cluestone.setType(CardType.ARTIFACT);
            cluestone.addActivatedAbility(new ActivatedAbility(
                    true, null,
                    List.of(new AwardManaOfColorsEffect(List.of(ManaColor.GREEN, ManaColor.WHITE))),
                    "Add {G} or {W}."));
            Permanent cluestonePermanent = new Permanent(cluestone);
            cluestonePermanent.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(cluestonePermanent);
            lenient().when(gameQueryService.isCreature(gd, cluestonePermanent)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, cluestonePermanent)).thenReturn(true);
            lenient().when(gameQueryService.getOverriddenLandManaColors(gd, cluestonePermanent)).thenReturn(List.of());

            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1Id));
            List<Integer> tappedIndices = new ArrayList<>();
            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                tappedIndices.add(permanentIndex);
                if (permanentIndex == gd.playerBattlefields.get(player1Id).indexOf(plains)) {
                    gd.playerManaPools.get(player1Id).add(ManaColor.WHITE);
                }
            };

            manager.tapLandsForCost(gd, player1Id, "{2}", 0, action, true, CAST);

            assertThat(tappedIndices).containsExactly(gd.playerBattlefields.get(player1Id).indexOf(plains));
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.AttackerDeclaration.class);
        }

        @Test
        @DisplayName("skips a land with a choice-triggering mana aura during attack tax payment")
        void skipsLandWithAttachedManaChoiceTriggerDuringAttackTaxPayment() {
            Permanent island = addUntappedLand("Island", ManaColor.BLUE);
            attachManaChoiceAura(island);
            addUntappedLand("Mountain", ManaColor.RED);

            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1Id));
            List<Integer> tappedIndices = new ArrayList<>();
            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                tappedIndices.add(permanentIndex);
                gd.playerManaPools.get(player1Id).add(ManaColor.RED);
            };

            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, true, CAST);

            assertThat(tappedIndices).containsExactly(2);
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.AttackerDeclaration.class);
        }

        @Test
        @DisplayName("skips a granted choice mana ability during attack tax payment")
        void skipsGrantedManaChoiceAbilityDuringAttackTaxPayment() {
            addUntappedCreatureWithGrantedAnyColorManaAbility("Bat");
            addUntappedLand("Mountain", ManaColor.RED);

            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(player1Id));
            List<Integer> tappedIndices = new ArrayList<>();
            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                tappedIndices.add(permanentIndex);
                gd.playerManaPools.get(player1Id).add(ManaColor.RED);
            };

            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, true, CAST);

            assertThat(tappedIndices).containsExactly(1);
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.AttackerDeclaration.class);
        }

        @Test
        @DisplayName("skips charge counter ability with zero counters during tapping")
        void skipsDepletedChargeCounterAbility() {
            denyActivation(addUntappedChargeCounterArtifact("Sphere of the Suns", 0));

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("taps charge counter ability when permanent has enough counters")
        void tapsChargeCounterAbilityWithCounters() {
            addUntappedChargeCounterArtifact("Sphere of the Suns", 2);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);
                return null;
            }).when(action).tap(eq(0), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, CAST);

            verify(action).tap(0, 0);
        }

        @Test
        @DisplayName("skips depleted artifact and taps land instead")
        void skipsDepletedArtifactTapsLandInstead() {
            addUntappedChargeCounterArtifact("Sphere of the Suns", 0);
            addUntappedLand("Forest", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
                return null;
            }).when(action).tap(eq(1), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, CAST);

            // Sphere at index 0 should be skipped, Forest at index 1 tapped
            verify(action, never()).tap(eq(0), any());
            verify(action).tap(1, 0);
        }

        @Test
        @DisplayName("skips Metalcraft mana ability without Metalcraft and taps land instead")
        void skipsMetalcraftAbilityWithoutMetalcraftTapsLandInstead() {
            denyActivation(addUntappedMetalcraftArtifact("Mox Opal"));
            addUntappedLand("Forest", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
                return null;
            }).when(action).tap(eq(1), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, CAST);

            // Mox Opal at index 0 should be skipped, Forest at index 1 tapped
            verify(action, never()).tap(eq(0), any());
            verify(action).tap(1, 0);
        }

        @Test
        @DisplayName("taps Metalcraft mana ability when Metalcraft is met")
        void tapsMetalcraftAbilityWhenMetalcraftMet() {
            addUntappedMetalcraftArtifact("Mox Opal");

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);
                return null;
            }).when(action).tap(eq(0), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{1}", 0, action, CAST);

            verify(action).tap(0, 0);
        }

        @Test
        @DisplayName("handles sacrifice mana ability that removes source from battlefield")
        void handlesSacrificeMidLoop() {
            // Shrine of Boundless Growth (sacrifice for mana) at index 0
            Permanent shrine = addUntappedChargeCounterColorlessManaArtifact("Shrine of Boundless Growth", 1);
            // Forest at index 1
            addUntappedLand("Forest", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);

            // When Forest is tapped (picked first for colored G demand), add green mana
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
                return null;
            }).when(action).tap(eq(1), eq(0));

            // When Shrine is activated, it sacrifices itself and adds 1 colorless mana
            lenient().doAnswer(invocation -> {
                gd.playerBattlefields.get(player1Id).remove(shrine);
                gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 1);
                return null;
            }).when(action).tap(eq(0), eq(0));

            // Cost is {1}{G} — needs both colorless from Shrine and green from Forest
            manager.tapLandsForCost(gd, player1Id, "{1}{G}", 0, action, CAST);

            // Color-aware order: Forest tapped first (matches unmet G), then Shrine for generic.
            // Shrine sacrificing itself between iterations doesn't break the loop since each
            // iteration re-scans the (now-shorter) battlefield.
            verify(action).tap(1, 0);
            verify(action).tap(0, 0);
        }

        @Test
        @DisplayName("uses a mana source before another source can sacrifice it")
        void usesSourceBeforeSacrificeManaAbility() {
            Card marbleDiamondCard = new Card();
            marbleDiamondCard.setType(CardType.ARTIFACT);
            marbleDiamondCard.setName("Marble Diamond");
            marbleDiamondCard.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.WHITE)), "Add {W}."));
            Permanent marbleDiamond = new Permanent(marbleDiamondCard);
            marbleDiamond.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(marbleDiamond);

            Card stokerCard = new Card();
            stokerCard.setType(CardType.CREATURE);
            stokerCard.setName("Krark-Clan Stoker");
            stokerCard.addActivatedAbility(new ActivatedAbility(
                    true, null,
                    List.of(new SacrificePermanentCost(
                                    new PermanentIsArtifactPredicate(), "an artifact", false),
                            new AwardManaEffect(ManaColor.RED, 2)),
                    "Add {R}{R}."));
            Permanent stoker = new Permanent(stokerCard);
            stoker.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(stoker);

            Permanent mountain = addUntappedLand("Mountain", ManaColor.RED);
            Permanent forest = addUntappedLand("Forest", ManaColor.GREEN);
            lenient().when(gameQueryService.isCreature(gd, marbleDiamond)).thenReturn(false);
            lenient().when(gameQueryService.canActivateManaAbility(gd, marbleDiamond)).thenReturn(true);
            lenient().when(gameQueryService.isCreature(gd, stoker)).thenReturn(true);
            lenient().when(gameQueryService.canActivateManaAbility(gd, stoker)).thenReturn(true);

            List<String> activationOrder = new ArrayList<>();
            AiManaManager.ManaTapAction action = (permanentIndex, abilityIndex) -> {
                Permanent source = gd.playerBattlefields.get(player1Id).get(permanentIndex);
                activationOrder.add(source.getCard().getName());
                source.tap();
                if (source == marbleDiamond) {
                    gd.playerManaPools.get(player1Id).add(ManaColor.WHITE);
                } else if (source == mountain) {
                    gd.playerManaPools.get(player1Id).add(ManaColor.RED);
                } else if (source == forest) {
                    gd.playerManaPools.get(player1Id).add(ManaColor.GREEN);
                } else if (source == stoker) {
                    gd.playerBattlefields.get(player1Id).remove(marbleDiamond);
                    gd.playerManaPools.get(player1Id).add(ManaColor.RED, 2);
                }
            };

            manager.tapLandsForCost(gd, player1Id, "{3}{R}{R}", 0, action, CAST);

            assertThat(activationOrder.indexOf("Marble Diamond"))
                    .isLessThan(activationOrder.indexOf("Krark-Clan Stoker"));
            assertThat(new ManaCost("{3}{R}{R}").canPay(
                    gd.playerManaPools.get(player1Id), 0)).isTrue();
        }

        @Test
        @DisplayName("prefers land producing unmet colored over basic of wrong color")
        void prefersMatchingColoredOverOtherBasic() {
            // [Island, Mountain] for cost {R} — Mountain should be picked even though it's later.
            addUntappedLand("Island", ManaColor.BLUE);
            addUntappedLand("Mountain", ManaColor.RED);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(eq(1), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{R}", 0, action, CAST);

            verify(action).tap(1, 0);
            verify(action, never()).tap(eq(0), any());
        }

        @Test
        @DisplayName("taps both Mountains for 1RR even when Islands precede them on battlefield")
        void tapsRightColorForDoubleRed() {
            // [Island, Island, Mountain, Mountain] for cost {1}{R}{R}.
            // Old slot-order iteration would tap Island, Island, Mountain and fail (R=1 < 2).
            // Color-aware picking should tap both Mountains first, then one Island for generic.
            addUntappedLand("Island 1", ManaColor.BLUE);
            addUntappedLand("Island 2", ManaColor.BLUE);
            addUntappedLand("Mountain 1", ManaColor.RED);
            addUntappedLand("Mountain 2", ManaColor.RED);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                int idx = invocation.getArgument(0);
                Permanent perm = gd.playerBattlefields.get(player1Id).get(idx);
                ManaColor color = perm.getCard().getName().startsWith("Mountain") ? ManaColor.RED : ManaColor.BLUE;
                gd.playerManaPools.get(player1Id).add(color, 1);
                return null;
            }).when(action).tap(any(int.class), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{1}{R}{R}", 0, action, CAST);

            // Both Mountains must be tapped for the RR requirement
            verify(action).tap(2, 0);
            verify(action).tap(3, 0);
            // And exactly one Island covers the generic 1
            ManaPool pool = gd.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
        }

        @Test
        @DisplayName("prefers specialized basic over dual land when both can pay colored")
        void prefersBasicOverDual() {
            // Rootbound Crag (R/G) at index 0, Mountain at index 1. Cost {R}.
            // Both can pay {R}, but Mountain is specialized so should be tapped to save the dual.
            addUntappedDualLand("Rootbound Crag", ManaColor.RED, ManaColor.GREEN);
            addUntappedLand("Mountain", ManaColor.RED);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(eq(1), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{R}", 0, action, CAST);

            verify(action).tap(1, 0);
            verify(action, never()).tap(eq(0), any());
        }

        @Test
        @DisplayName("chooses a complete payment plan that avoids an attached tap trigger")
        void avoidsAttachedTapTriggerWhenOtherSourcesCanPay() {
            Permanent plains = addUntappedLand("Plains", ManaColor.WHITE);
            addUntappedLand("Forest", ManaColor.GREEN);
            addUntappedLand("Island", ManaColor.BLUE);

            UUID player2Id = UUID.randomUUID();
            gd.orderedPlayerIds.add(player2Id);
            gd.playerIds.add(player2Id);
            gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));

            Card auraCard = new Card();
            auraCard.setName("Blight");
            auraCard.setType(CardType.ENCHANTMENT);
            auraCard.addTrigger(Triggers.enchantedPermanentBecomesTapped(),
                    new DestroyTargetPermanentEffect(Subjects.attached()));
            Permanent aura = new Permanent(auraCard);
            aura.setAttachedTo(plains.getId());
            gd.playerBattlefields.get(player2Id).add(aura);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                int index = invocation.getArgument(0);
                ManaColor color = index == 1 ? ManaColor.GREEN : ManaColor.BLUE;
                gd.playerManaPools.get(player1Id).add(color);
                return null;
            }).when(action).tap(any(int.class), eq(0));

            manager.tapLandsForCost(gd, player1Id, "{1}{G}", 0, action, CAST);

            verify(action, never()).tap(eq(0), any());
            verify(action).tap(1, 0);
            verify(action).tap(2, 0);
        }

        /**
         * Cavern of Souls, Ancient Ziggurat and Somberwald Sage pay into buckets an ordinary cost
         * cannot draw from. Planning against them built plans that tapped every source and still
         * left the cost unpaid, so the AI sent a cast the engine had to refuse — with the lands
         * already spent.
         */
        @Nested
        @DisplayName("spend-restricted mana sources")
        class SpendRestrictedManaSources {

            private void addSubtypeRestrictedSource(String name) {
                Card card = new Card();
                card.setName(name);
                card.setType(CardType.LAND);
                card.addActivatedAbility(new ActivatedAbility(
                        true, null, List.of(new AwardAnyColorManaEffect(1, ManaSpendRestriction.CHOSEN_SUBTYPE_CREATURE)),
                        "{T}: Add one mana of any color. Spend this mana only to cast a creature "
                                + "spell of the chosen type."));
                Permanent perm = new Permanent(card);
                perm.setSummoningSick(false);
                gd.playerBattlefields.get(player1Id).add(perm);
                lenient().when(gameQueryService.isCreature(gd, perm)).thenReturn(false);
                lenient().when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(true);
                lenient().when(gameQueryService.getOverriddenLandManaColors(gd, perm)).thenReturn(List.of());
            }

            @Test
            @DisplayName("the plan spends basics rather than a subtype-restricted source")
            void planSkipsSubtypeRestrictedSource() {
                addSubtypeRestrictedSource("Cavern of Souls");
                addUntappedLand("Forest", ManaColor.GREEN);
                addUntappedLand("Plains", ManaColor.WHITE);

                AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
                manager.tapLandsForCost(gd, player1Id, "{2}", 0, action, CAST);

                verify(action).tap(1, 0);
                verify(action).tap(2, 0);
                verify(action, never()).tap(eq(0), any());
            }

            @Test
            @DisplayName("a subtype-restricted source is not counted toward the virtual pool")
            void virtualPoolSkipsSubtypeRestrictedSource() {
                addSubtypeRestrictedSource("Cavern of Souls");
                addUntappedLand("Forest", ManaColor.GREEN);

                VirtualManaPool virtual = manager.buildVirtualManaPool(gd, player1Id);

                assertThat(virtual.getTotal()).isEqualTo(1);
                assertThat(virtual.get(ManaColor.COLORLESS)).isZero();
            }
        }
    }

    // ── tapCreaturesForCost ─────────────────────────────────────────

    @Nested
    @DisplayName("tapCreaturesForCost")
    class TapCreaturesForCost {

        @Test
        @DisplayName("only taps creatures, not lands")
        void onlyTapsCreatures() {
            addUntappedLand(ManaColor.GREEN);
            Card card = createManaCreature("Elf", ManaColor.GREEN);
            Permanent elf = new Permanent(card);
            elf.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(elf);
            when(gameQueryService.isCreature(gd, elf)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, elf)).thenReturn(true);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1,
                        ManaProvenance.of(ManaSourceTrait.CREATURE));
                return null;
            }).when(action).tap(eq(1), eq(0));

            manager.tapCreaturesForCost(gd, player1Id, "{G}", 0, action, CAST);

            // Index 1 because the land is at index 0
            verify(action).tap(1, 0);
        }

        @Test
        @DisplayName("does not tap if creature mana already covers cost")
        void alreadyHasEnoughCreatureMana() {
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapCreaturesForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("skips tapped creatures")
        void skipsTappedCreatures() {
            Card card = createManaCreature("Tapped Elf", ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            perm.tap();
            gd.playerBattlefields.get(player1Id).add(perm);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapCreaturesForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("skips summoning sick creatures without haste")
        void skipsSummoningSickCreatures() {
            Card card = createManaCreature("Sick Elf", ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(true);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.isSummoningSickForTapCost(gd, perm, player1Id)).thenReturn(true);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapCreaturesForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("skips creatures that cannot activate mana abilities")
        void skipsCreaturesCannotActivateMana() {
            Card card = createManaCreature("Locked Elf", ManaColor.GREEN);
            Permanent perm = new Permanent(card);
            perm.setSummoningSick(false);
            gd.playerBattlefields.get(player1Id).add(perm);
            when(gameQueryService.isCreature(gd, perm)).thenReturn(true);
            when(gameQueryService.canActivateManaAbility(gd, perm)).thenReturn(false);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapCreaturesForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("handles null battlefield gracefully")
        void handlesNullBattlefield() {
            gd.playerBattlefields.remove(player1Id);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapCreaturesForCost(gd, player1Id, "{G}", 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("stops tapping when awaiting input is triggered by a mana ability")
        void stopsWhenAwaitingInput() {
            // Two mana creatures: first tap triggers a color choice, second should NOT be tapped
            addUntappedCreature("Drover 1", ManaColor.GREEN);
            addUntappedCreature("Drover 2", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(null, null, null, null, java.util.List.of(), "Choose a color."));
                return null;
            }).when(action).tap(eq(0), any());

            manager.tapCreaturesForCost(gd, player1Id, "{1}{G}", 0, action, CAST);

            verify(action).tap(eq(0), any());
            verify(action, never()).tap(eq(1), any());
        }

        @Test
        @DisplayName("continues tapping when ATTACKER_DECLARATION is already set (attack tax payment)")
        void continuesTappingDuringAttackerDeclaration() {
            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

            addUntappedCreature("Elf 1", ManaColor.GREEN);
            addUntappedCreature("Elf 2", ManaColor.GREEN);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1,
                        ManaProvenance.of(ManaSourceTrait.CREATURE));
                return null;
            }).when(action).tap(any(int.class), any());

            manager.tapCreaturesForCost(gd, player1Id, "{G}{G}", 0, action, CAST);

            verify(action).tap(eq(0), any());
            verify(action).tap(eq(1), any());
        }
    }

    // ── tapLandsForXSpell ───────────────────────────────────────────

    @Nested
    @DisplayName("tapLandsForXSpell")
    class TapLandsForXSpell {

        @Test
        @DisplayName("does not tap if pool already covers X cost")
        void alreadyHasEnough() {
            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 3);
            Card xSpell = new Card();
            xSpell.setManaCost("{X}{R}");

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForXSpell(gd, player1Id, xSpell, 2, 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("taps lands for X spell without color restriction")
        void xSpellWithoutColorRestriction() {
            Card xSpell = new Card();
            xSpell.setManaCost("{X}{R}");

            addUntappedLand("Mountain", ManaColor.RED);
            addUntappedLand("Mountain 2", ManaColor.RED);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(any(int.class), eq(0));

            // xValue=1, so total cost is {1}{R} = 2 mana
            manager.tapLandsForXSpell(gd, player1Id, xSpell, 1, 0, action, CAST);

            verify(action).tap(0, 0);
            verify(action).tap(1, 0);
        }

        @Test
        @DisplayName("applies a generic cost modifier once for repeated X symbols")
        void repeatedXUsesGenericModifierOnce() {
            Card xSpell = new Card();
            xSpell.setManaCost("{X}{X}{R}");

            addUntappedLand("Mountain 1", ManaColor.RED);
            addUntappedLand("Mountain 2", ManaColor.RED);
            addUntappedLand("Mountain 3", ManaColor.RED);
            addUntappedLand("Mountain 4", ManaColor.RED);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(any(int.class), eq(0));

            manager.tapLandsForXSpell(gd, player1Id, xSpell, 2, -1, action, CAST);

            verify(action).tap(0, 0);
            verify(action).tap(1, 0);
            verify(action).tap(2, 0);
            verify(action).tap(3, 0);
        }

        @Test
        @DisplayName("taps lands for X spell with color restriction")
        void xSpellWithColorRestriction() {
            Card xSpell = new Card();
            xSpell.setManaCost("{X}");
            xSpell.setXColorRestriction(ManaColor.RED);

            addUntappedLand("Mountain", ManaColor.RED);

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(eq(0), eq(0));

            manager.tapLandsForXSpell(gd, player1Id, xSpell, 1, 0, action, CAST);

            verify(action).tap(0, 0);
        }

        @Test
        @DisplayName("handles null battlefield gracefully")
        void handlesNullBattlefield() {
            gd.playerBattlefields.remove(player1Id);
            Card xSpell = new Card();
            xSpell.setManaCost("{X}{R}");

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            manager.tapLandsForXSpell(gd, player1Id, xSpell, 1, 0, action, CAST);

            verify(action, never()).tap(any(int.class), any());
        }

        @Test
        @DisplayName("stops tapping when awaiting input is triggered by a mana ability")
        void stopsWhenAwaitingInput() {
            // Three lands needed for {X}{R} with X=2, but first tap triggers awaiting input
            addUntappedLand("Mountain 1", ManaColor.RED);
            addUntappedLand("Mountain 2", ManaColor.RED);
            addUntappedLand("Mountain 3", ManaColor.RED);

            Card xSpell = new Card();
            xSpell.setManaCost("{X}{R}");

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(null, null, null, null, java.util.List.of(), "Choose a color."));
                return null;
            }).when(action).tap(eq(0), any());

            manager.tapLandsForXSpell(gd, player1Id, xSpell, 2, 0, action, CAST);

            verify(action).tap(eq(0), any());
            verify(action, never()).tap(eq(1), any());
            verify(action, never()).tap(eq(2), any());
        }

        @Test
        @DisplayName("continues tapping when ATTACKER_DECLARATION is already set (attack tax payment)")
        void continuesTappingDuringAttackerDeclaration() {
            gd.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gd.activePlayerId));

            addUntappedLand("Mountain 1", ManaColor.RED);
            addUntappedLand("Mountain 2", ManaColor.RED);
            addUntappedLand("Mountain 3", ManaColor.RED);

            Card xSpell = new Card();
            xSpell.setManaCost("{X}{R}");

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(any(int.class), any());

            // xValue=2, so total cost is {2}{R} = 3 mana
            manager.tapLandsForXSpell(gd, player1Id, xSpell, 2, 0, action, CAST);

            verify(action).tap(eq(0), any());
            verify(action).tap(eq(1), any());
            verify(action).tap(eq(2), any());
        }

        @Test
        @DisplayName("skips depleted charge counter artifact for X spell")
        void skipsDepletedChargeCounterArtifactForXSpell() {
            addUntappedChargeCounterArtifact("Sphere of the Suns", 0);
            addUntappedLand("Mountain", ManaColor.RED);

            Card xSpell = new Card();
            xSpell.setManaCost("{X}{R}");

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(eq(1), eq(0));

            manager.tapLandsForXSpell(gd, player1Id, xSpell, 0, 0, action, CAST);

            // Sphere at index 0 skipped, Mountain at index 1 tapped
            verify(action, never()).tap(eq(0), any());
            verify(action).tap(1, 0);
        }

        @Test
        @DisplayName("does not count or tap a depleted non-charge counter mana source for an X spell")
        void skipsDepletedNonChargeCounterSourceForXSpell() {
            Permanent channeler = addUntappedMinusCounterManaCreature("Channeler Initiate", 1);
            addUntappedLand("Swamp 1", ManaColor.BLACK);
            addUntappedLand("Swamp 2", ManaColor.BLACK);

            Card xSpell = new Card();
            xSpell.setManaCost("{X}{B}{B}");

            VirtualManaPool virtualPool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(virtualPool.getTotal()).isEqualTo(3);
            assertThat(manager.calculateMaxAffordableX(gd, player1Id, xSpell, virtualPool, 0)).isEqualTo(1);

            channeler.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 0);
            denyActivation(channeler); // the counter its cost removes is gone
            virtualPool = manager.buildVirtualManaPool(gd, player1Id);
            assertThat(virtualPool.getTotal()).isEqualTo(2);
            assertThat(manager.calculateMaxAffordableX(gd, player1Id, xSpell, virtualPool, 0)).isZero();

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.BLACK, 1);
                return null;
            }).when(action).tap(any(int.class), eq(0));

            manager.tapLandsForXSpell(gd, player1Id, xSpell, 1, 0, action, CAST);

            verify(action, never()).tap(eq(0), any());
            verify(action).tap(1, 0);
            verify(action).tap(2, 0);
        }

        @Test
        @DisplayName("skips Metalcraft mana ability without Metalcraft for X spell")
        void skipsMetalcraftAbilityWithoutMetalcraftForXSpell() {
            denyActivation(addUntappedMetalcraftArtifact("Mox Opal"));
            addUntappedLand("Mountain", ManaColor.RED);

            Card xSpell = new Card();
            xSpell.setManaCost("{X}{R}");

            AiManaManager.ManaTapAction action = mock(AiManaManager.ManaTapAction.class);
            lenient().doAnswer(invocation -> {
                gd.playerManaPools.get(player1Id).add(ManaColor.RED, 1);
                return null;
            }).when(action).tap(eq(1), eq(0));

            manager.tapLandsForXSpell(gd, player1Id, xSpell, 0, 0, action, CAST);

            // Mox Opal at index 0 skipped, Mountain at index 1 tapped
            verify(action, never()).tap(eq(0), any());
            verify(action).tap(1, 0);
        }
    }

    // ── calculateMaxAffordableX ─────────────────────────────────────

    @Nested
    @DisplayName("calculateMaxAffordableX")
    class CalculateMaxAffordableX {

        @Test
        @DisplayName("calculates max X from pool")
        void calculatesMaxX() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            // {X}{R} with 5R: pay 1R for the colored cost, 4 left for X
            int maxX = manager.calculateMaxAffordableX(gd, player1Id, card, pool, 0);
            assertThat(maxX).isEqualTo(4);
        }

        @Test
        @DisplayName("subtracts cost modifier")
        void subtractsCostModifier() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            int maxX = manager.calculateMaxAffordableX(gd, player1Id, card, pool, 1);
            assertThat(maxX).isEqualTo(3);
        }

        @Test
        @DisplayName("applies a generic cost modifier once for repeated X symbols")
        void repeatedXUsesGenericModifierOnce() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 8);

            Card card = new Card();
            card.setManaCost("{X}{X}{U}{U}");

            int maxX = manager.calculateMaxAffordableX(gd, player1Id, card, pool, -1);

            assertThat(maxX).isEqualTo(3);
        }

        @Test
        @DisplayName("never returns negative")
        void neverNegative() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            int maxX = manager.calculateMaxAffordableX(gd, player1Id, card, pool, 5);
            assertThat(maxX).isGreaterThanOrEqualTo(0);
        }

        @Test
        @DisplayName("handles X color restriction")
        void handlesXColorRestriction() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 3);
            pool.add(ManaColor.GREEN, 2);

            Card card = new Card();
            card.setManaCost("{X}");
            card.setXColorRestriction(ManaColor.RED);

            // With red restriction, only red mana can be used for X
            int maxX = manager.calculateMaxAffordableX(gd, player1Id, card, pool, 0);
            assertThat(maxX).isEqualTo(3);
        }

        @Test
        @DisplayName("accounts for hybrid symbols")
        void accountsForHybridSymbols() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 2);
            pool.add(ManaColor.GREEN, 1);

            Card card = new Card();
            card.setManaCost("{X}{G/U}{G/U}");

            int maxX = manager.calculateMaxAffordableX(gd, player1Id, card, pool, 0);

            assertThat(maxX).isEqualTo(1);
        }
    }

    // ── calculateSmartX ─────────────────────────────────────────────

    @Nested
    @DisplayName("calculateSmartX")
    class CalculateSmartX {

        @Test
        @DisplayName("returns 0 when maxX is 0")
        void zeroWhenNoMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            int x = manager.calculateSmartX(gd, card, null, pool, 0);
            assertThat(x).isZero();
        }

        @Test
        @DisplayName("returns maxX when no target")
        void maxXWhenNoTarget() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            int x = manager.calculateSmartX(gd, card, null, pool, 0);
            assertThat(x).isEqualTo(4);
        }

        @Test
        @DisplayName("caps X at the number of players in the game")
        void capsAtPlayersInGame() {
            gd.orderedPlayerIds.add(UUID.randomUUID());
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 5);

            Card card = new Card();
            card.setManaCost("{X}{G}");
            card.setXValueCap(new PlayersInGame());

            int x = manager.calculateSmartX(gd, player1Id, card, null, pool, 0);

            assertThat(x).isEqualTo(2);
        }

        @Test
        @DisplayName("caps X at creature toughness when targeting creature")
        void capsAtToughness() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 10);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            Card targetCard = createCreature("Bear", 2, 3, CardColor.GREEN);
            Permanent target = new Permanent(targetCard);
            gd.playerBattlefields.get(player1Id).add(target);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.isCreature(gd, target)).thenReturn(true);
            when(gameQueryService.getEffectiveToughness(gd, target)).thenReturn(3);

            int x = manager.calculateSmartX(gd, card, target.getId(), pool, 0);
            assertThat(x).isEqualTo(3);
        }

        @Test
        @DisplayName("uses maxX if target toughness exceeds available mana")
        void usesMaxXIfToughnessExceedsMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 3);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            Card targetCard = createCreature("Dragon", 5, 10, CardColor.RED);
            Permanent target = new Permanent(targetCard);
            gd.playerBattlefields.get(player1Id).add(target);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.isCreature(gd, target)).thenReturn(true);
            when(gameQueryService.getEffectiveToughness(gd, target)).thenReturn(10);

            int x = manager.calculateSmartX(gd, card, target.getId(), pool, 0);
            // maxX = 2, toughness = 10, so X = min(10, 2) = 2
            assertThat(x).isEqualTo(2);
        }

        @Test
        @DisplayName("matches mana value for requiresManaValueEqualsX spells")
        void matchesManaValueForGraveyardReturn() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 5);

            Card card = new Card();
            card.setManaCost("{X}{B}");
            card.addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.BATTLEFIELD)
                    .targetGraveyard(true)
                    .requiresManaValueEqualsX(true)
                    .build());

            Card graveyardCreature = createCreature("Bear", 2, 2, CardColor.GREEN);
            graveyardCreature.setManaCost("{1}{G}");
            gd.playerGraveyards.get(player1Id).add(graveyardCreature);

            when(gameQueryService.findCardInGraveyardById(gd, graveyardCreature.getId()))
                    .thenReturn(graveyardCreature);

            int x = manager.calculateSmartX(gd, card, graveyardCreature.getId(), pool, 0);
            // Bear has mana value 2, so X should be 2
            assertThat(x).isEqualTo(2);
        }

        @Test
        @DisplayName("returns 0 for requiresManaValueEqualsX when mana value exceeds maxX")
        void returnsZeroWhenManaValueExceedsMaxX() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 2);

            Card card = new Card();
            card.setManaCost("{X}{B}");
            card.addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.BATTLEFIELD)
                    .targetGraveyard(true)
                    .requiresManaValueEqualsX(true)
                    .build());

            Card expensiveCreature = createCreature("Dragon", 5, 5, CardColor.RED);
            expensiveCreature.setManaCost("{4}{R}{R}");
            gd.playerGraveyards.get(player1Id).add(expensiveCreature);

            when(gameQueryService.findCardInGraveyardById(gd, expensiveCreature.getId()))
                    .thenReturn(expensiveCreature);

            int x = manager.calculateSmartX(gd, card, expensiveCreature.getId(), pool, 0);
            // Dragon has mana value 6, maxX = 1, so X = 0
            assertThat(x).isZero();
        }

        @Test
        @DisplayName("returns maxX when target is not a creature")
        void maxXWhenTargetNotCreature() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            UUID targetId = UUID.randomUUID();
            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(null);

            int x = manager.calculateSmartX(gd, card, targetId, pool, 0);
            assertThat(x).isEqualTo(4);
        }

        @Test
        @DisplayName("returns maxX when target permanent exists but is not a creature")
        void maxXWhenTargetIsNonCreaturePermanent() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5);

            Card card = new Card();
            card.setManaCost("{X}{R}");

            Card artifactCard = new Card();
            artifactCard.setName("Sol Ring");
            artifactCard.setType(CardType.ARTIFACT);
            Permanent target = new Permanent(artifactCard);
            gd.playerBattlefields.get(player1Id).add(target);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.isCreature(gd, target)).thenReturn(false);

            int x = manager.calculateSmartX(gd, card, target.getId(), pool, 0);
            assertThat(x).isEqualTo(4);
        }

        @Test
        @DisplayName("requiresManaValueEqualsX falls through when graveyard card not found")
        void requiresManaValueEqualsXGraveyardCardNotFound() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 5);

            Card card = new Card();
            card.setManaCost("{X}{B}");
            card.addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.BATTLEFIELD)
                    .targetGraveyard(true)
                    .requiresManaValueEqualsX(true)
                    .build());

            UUID fakeTargetId = UUID.randomUUID();
            when(gameQueryService.findCardInGraveyardById(gd, fakeTargetId)).thenReturn(null);
            // After break, falls through to findPermanentById which also returns null → maxX
            when(gameQueryService.findPermanentById(gd, fakeTargetId)).thenReturn(null);

            int x = manager.calculateSmartX(gd, card, fakeTargetId, pool, 0);
            assertThat(x).isEqualTo(4);
        }
    }

    // ── addCardManaToPool ───────────────────────────────────────────

    @Nested
    @DisplayName("addCardManaToPool")
    class AddCardManaToPool {

        @Test
        @DisplayName("adds a basic land's mana to the pool")
        void addsBasicLandMana() {
            Card card = createLand("Forest", ManaColor.GREEN);
            ManaPool pool = new ManaPool();

            manager.addCardManaToPool(gd, card, pool);

            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        /**
         * The Hard AI picks which land to play by how many spells the resulting pool could cast.
         * Booking City of Brass as colorless made it cover generic costs and no colored pip, so a
         * hand of colored spells rated it below a basic of the wrong color.
         */
        @Test
        @DisplayName("offers every color for an any-color land, worth one mana in total")
        void addsAnyColorAsEveryColor() {
            Card card = createAnyColorLand("City of Brass");
            VirtualManaPool pool = new VirtualManaPool();

            manager.addCardManaToPool(gd, card, pool);

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotal()).as("one tap is still one mana").isEqualTo(1);
        }

        @Test
        @DisplayName("an any-color land pays a colored pip the hypothetical pool is short of")
        void anyColorLandCoversColoredPip() {
            VirtualManaPool pool = new VirtualManaPool();
            pool.add(ManaColor.GREEN, 1);

            manager.addCardManaToPool(gd, createAnyColorLand("City of Brass"), pool);

            assertThat(new ManaCost("{1}{U}").canPay(pool, 0)).isTrue();
        }

        @Test
        @DisplayName("adds every mana ability of a land with several")
        void addsActivatedAbilities() {
            Card card = createDualLand("Rootbound Crag", ManaColor.RED, ManaColor.GREEN);
            VirtualManaPool pool = new VirtualManaPool();

            manager.addCardManaToPool(gd, card, pool);

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getFlexibleOvercount()).isEqualTo(1);
        }

        @Test
        @DisplayName("skips chosen-subtype any-color mana — its mana is spend-restricted")
        void skipsChosenSubtypeMana() {
            Card card = new Card();
            card.setName("Pillar of Origins");
            card.setType(CardType.ARTIFACT);
            card.addActivatedAbility(new ActivatedAbility(true, null, List.of(new AwardAnyColorManaEffect(1, ManaSpendRestriction.CHOSEN_SUBTYPE_CREATURE)), "{T}: Add one mana of any color."));
            ManaPool pool = new ManaPool();

            manager.addCardManaToPool(gd, card, pool);

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("handles card with no mana production")
        void handlesNonManaCard() {
            Card card = new Card();
            card.setName("Grizzly Bears");
            card.setType(CardType.CREATURE);
            ManaPool pool = new ManaPool();

            manager.addCardManaToPool(gd, card, pool);

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("includes charge counter mana ability for hypothetical card evaluation")
        void includesChargeCounterAbilityForHypotheticalEvaluation() {
            // addCardManaToPool is used for hypothetical evaluation (no permanent),
            // so charge counter costs should be assumed payable
            Card card = createChargeCounterManaArtifact("Sphere of the Suns");
            // The Hard AI's land comparison passes a VirtualManaPool, which is what collapses a
            // mutually exclusive any-color source back to the one mana a tap yields.
            VirtualManaPool pool = new VirtualManaPool();

            manager.addCardManaToPool(gd, card, pool);

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("includes Metalcraft mana ability for hypothetical card evaluation")
        void includesMetalcraftAbilityForHypotheticalEvaluation() {
            // addCardManaToPool is used for hypothetical evaluation (no game state),
            // so timing restrictions should be assumed met
            Card card = createMetalcraftManaArtifact("Mox Opal");
            VirtualManaPool pool = new VirtualManaPool();

            manager.addCardManaToPool(gd, card, pool);

            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(1);
        }
    }

    // ── getProducedColors ───────────────────────────────────────────

    @Nested
    @DisplayName("getProducedColors")
    class GetProducedColors {

        @Test
        @DisplayName("returns single color for basic land")
        void singleColorForBasicLand() {
            Card card = createLand("Forest", ManaColor.GREEN);

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).containsExactly(ManaColor.GREEN);
        }

        /** CR 105.4: an any-color land covers the five colors, never a {@code {C}} requirement. */
        @Test
        @DisplayName("returns the five colors for any-color land")
        void fiveColorsForAnyColorLand() {
            Card card = createAnyColorLand("City of Brass");

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).containsExactlyInAnyOrderElementsOf(ManaColor.COLORS);
        }

        @Test
        @DisplayName("returns both colors for dual land activated abilities")
        void bothColorsForDualLand() {
            Card card = createDualLand("Rootbound Crag", ManaColor.RED, ManaColor.GREEN);

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).containsExactlyInAnyOrder(ManaColor.RED, ManaColor.GREEN);
        }

        @Test
        @DisplayName("returns empty set for card with no mana production")
        void emptyForNonManaCard() {
            Card card = new Card();
            card.setName("Bear");
            card.setType(CardType.CREATURE);

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).isEmpty();
        }

        @Test
        @DisplayName("combines the colors of every mana ability")
        void combinesColorsOfEveryManaAbility() {
            Card card = new Card();
            card.setName("Special Land");
            card.setType(CardType.LAND);
            card.addActivatedAbility(ManaAbilities.tapFor(ManaColor.WHITE));
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardManaEffect(ManaColor.BLUE)), "Add U"));

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).containsExactlyInAnyOrder(ManaColor.WHITE, ManaColor.BLUE);
        }

        @Test
        @DisplayName("returns the five colors for activated AwardAnyColorManaEffect")
        void fiveColorsForActivatedAnyColorAbility() {
            Card card = new Card();
            card.setName("Exotic Orchard");
            card.setType(CardType.LAND);
            card.addActivatedAbility(new ActivatedAbility(
                    true, null, List.of(new AwardAnyColorManaEffect()), "Add any"));

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).containsExactlyInAnyOrderElementsOf(ManaColor.COLORS);
        }

        @Test
        @DisplayName("ignores non-free-tap activated abilities")
        void ignoresNonFreeTapAbilities() {
            Card card = new Card();
            card.setName("Land");
            card.setType(CardType.LAND);
            // Ability requires mana cost, not free
            card.addActivatedAbility(new ActivatedAbility(
                    true, "{1}", List.of(new AwardManaEffect(ManaColor.RED)), "Add R"));

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).isEmpty();
        }

        @Test
        @DisplayName("pain land returns all three colors including colorless")
        void painLandReturnsAllColors() {
            Card card = createPainLand("Karplusan Forest", ManaColor.RED, ManaColor.GREEN);

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).containsExactlyInAnyOrder(ManaColor.COLORLESS, ManaColor.RED, ManaColor.GREEN);
        }

        @Test
        @DisplayName("colorless mana per charge counter ability returns colorless")
        void colorlessManaPerChargeCounterReturnsColorless() {
            Card card = createChargeCounterColorlessManaArtifact("Shrine of Boundless Growth");

            Set<ManaColor> colors = manager.getProducedColors(card);

            assertThat(colors).containsExactly(ManaColor.COLORLESS);
        }
    }

    @Test
    @DisplayName("A convoke cost all mana sources together can't pay is refused without trying single plans")
    void rejectsUnpayableConvokeCostWithoutEnumeratingEveryManaPlan() {
        for (int i = 0; i < 12; i++) {
            addUntappedLand("Forest " + i, ManaColor.GREEN);
        }
        // Every plan the search judges reads the contributions once.
        AtomicInteger judgedPlans = new AtomicInteger();
        Map<UUID, ManaColor> convokeContributions = new LinkedHashMap<>() {
            @Override
            public Set<Map.Entry<UUID, ManaColor>> entrySet() {
                judgedPlans.incrementAndGet();
                return super.entrySet();
            }
        };
        for (int i = 0; i < 20; i++) {
            convokeContributions.put(UUID.randomUUID(), ManaColor.GREEN);
        }

        assertThat(manager.canPayCostWithConvoke(gd, player1Id, "{21}{R}", 0, Set.of(), convokeContributions, CAST))
                .isFalse();

        assertThat(judgedPlans).as("the mana floating, then every source at once").hasValue(2);
    }
}
