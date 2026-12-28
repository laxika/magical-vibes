package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.a.AetherHub;
import com.github.laxika.magicalvibes.cards.a.AncientZiggurat;
import com.github.laxika.magicalvibes.cards.b.BorosSignet;
import com.github.laxika.magicalvibes.cards.c.CavernOfSouls;
import com.github.laxika.magicalvibes.cards.c.CrypticTrilobite;
import com.github.laxika.magicalvibes.cards.f.Fireball;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InfernalDarkness;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.r.RosheenMeanderer;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("An AI pays with mana only some spells or abilities may be paid with")
class AiRestrictedManaPaymentTest {

    enum Difficulty { EASY, MEDIUM, HARD }

    private GameTestHarness harness;
    private Player player;
    private GameData gd;
    private AiManaManager manaManager;

    @BeforeEach
    void mainPhase() {
        harness = new GameTestHarness();
        player = harness.getPlayer1();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(player, List.of());
        harness.setHand(harness.getPlayer2(), List.of());
        harness.setLibrary(player, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(harness.getPlayer2(), List.of(new Forest(), new Forest(), new Forest()));
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService(),
                harness.getGameActionAvailabilityService().manaSpendRules());
    }

    private Permanent put(Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    private Permanent put(Card card, CounterType counter, int count) {
        Permanent permanent = put(card);
        permanent.setCounterCount(counter, count);
        return permanent;
    }

    private AiManaManager.ManaTapAction activating() {
        return new AiManaManager.ManaTapAction() {
            @Override
            public void tap(int permanentIndex, Integer abilityIndex) {
                harness.getGameService().activateAbility(gd, player, permanentIndex, abilityIndex, null, null, null,
                        null, null, ManaPaymentIntent.unspecified());
            }

            @Override
            public void chooseManaColor(String key) {
                harness.getGameService().handleInteractionAnswer(gd, player,
                        new InteractionAnswer.ListOptionChosen(key));
            }
        };
    }

    private boolean canPay(Card spell, String cost) {
        return manaManager.canPay(gd, player.getId(),
                manaManager.dueFor(gd, player.getId(), spell, new ManaCost(cost), 0, 0), Set.of());
    }

    /**
     * Asserts that the AI finds {@code cost} of {@code spell} payable, its pool of all it could make agreeing, and that
     * the sources it taps pay for it.
     */
    private void pays(Card spell, String cost) {
        assertThat(poolPays(spell, cost)).isTrue();
        assertThat(canPay(spell, cost)).isTrue();
        assertThat(manaManager.tapSourcesPaying(gd, player.getId(),
                manaManager.dueFor(gd, player.getId(), spell, new ManaCost(cost), 0, 0), activating(), Set.of()))
                .isTrue();
        assertThat(manaManager.covers(gd, player.getId(), gd.playerManaPools.get(player.getId()),
                manaManager.dueFor(gd, player.getId(), spell, new ManaCost(cost), 0, 0))).isTrue();
    }

    private void paysNeither(Card spell, String cost) {
        assertThat(poolPays(spell, cost)).isFalse();
        assertThat(canPay(spell, cost)).isFalse();
    }

    private boolean poolPays(Card spell, String cost) {
        return manaManager.covers(gd, player.getId(), manaManager.buildVirtualManaPoolForCast(gd, player.getId()),
                manaManager.dueFor(gd, player.getId(), spell, new ManaCost(cost), 0, 0));
    }

    private Permanent cavernOfBears() {
        Permanent cavern = put(new CavernOfSouls());
        cavern.setChosenSubtype(CardSubtype.BEAR);
        return cavern;
    }

    @Test
    @CardUsed({AncientZiggurat.class, GrizzlyBears.class, Shock.class})
    @DisplayName("Mana for creature spells pays for a creature in the colors it needs, not for an instant")
    void creatureMana() {
        put(new AncientZiggurat());
        put(new AncientZiggurat());

        paysNeither(new Shock(), "{R}");
        paysNeither(new GrizzlyBears(), "{2}{G}");
        pays(new GrizzlyBears(), "{1}{G}");
    }

    @Test
    @CardUsed({AncientZiggurat.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Mana only the spell can be paid with is spent before mana anything can be paid with")
    void restrictedManaFirst() {
        Permanent forest = put(new Forest());
        Permanent ziggurat = put(new AncientZiggurat());

        pays(new GrizzlyBears(), "{G}");

        assertThat(ziggurat.isTapped()).isTrue();
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @CardUsed({CavernOfSouls.class, Forest.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("A land gives its restricted mana or its other mana, not both")
    void eitherMana() {
        cavernOfBears();
        put(new Forest());

        paysNeither(new GrizzlyBears(), "{1}{G}{G}");
        paysNeither(new HillGiant(), "{R}");
        assertThat(canPay(new HillGiant(), "{1}{G}")).isTrue();
        pays(new GrizzlyBears(), "{G}{G}");
    }

    @Test
    @CardUsed({RosheenMeanderer.class, Mountain.class, Fireball.class})
    @DisplayName("Mana for costs with {X} pays for the X of a spell")
    void xMana() {
        put(new RosheenMeanderer());
        put(new Mountain());
        Fireball fireball = new Fireball();

        assertThat(manaManager.canPay(gd, player.getId(),
                manaManager.dueFor(gd, player.getId(), fireball, new ManaCost("{X}{R}"), 4, 0), Set.of())).isTrue();
        assertThat(manaManager.canPay(gd, player.getId(),
                manaManager.dueFor(gd, player.getId(), fireball, new ManaCost("{X}{R}"), 5, 0), Set.of())).isFalse();
        paysNeither(new HillGiant(), "{2}");
    }

    @Test
    @CardUsed({CrypticTrilobite.class, BorosSignet.class, HillGiant.class})
    @DisplayName("Mana for abilities pays for a mana ability whose mana pays for the spell")
    void abilityManaThroughASignet() {
        Permanent trilobite = put(new CrypticTrilobite());
        trilobite.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        put(new BorosSignet());

        paysNeither(new HillGiant(), "{2}{R}");
        pays(new HillGiant(), "{W}{R}");
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isEqualTo(2);
        assertThat(trilobite.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AncientZiggurat.class, InfernalDarkness.class, HillGiant.class, Shock.class})
    @DisplayName("Mana of another color a land makes instead keeps its restriction")
    void replacedManaKeepsItsRestriction() {
        put(new AncientZiggurat());
        put(new InfernalDarkness());

        paysNeither(new Shock(), "{B}");
        paysNeither(new HillGiant(), "{R}");
        pays(new HillGiant(), "{B}");
    }

    @Test
    @CardUsed({AetherHub.class, HillGiant.class})
    @DisplayName("One energy counter pays for one mana ability")
    void energyIsSpentOnce() {
        put(new AetherHub());
        put(new AetherHub());
        gd.playerEnergyCounters.put(player.getId(), 1);

        assertThat(canPay(new HillGiant(), "{R}{G}")).isFalse();
        pays(new HillGiant(), "{1}{G}");
        assertThat(gd.playerEnergyCounters.get(player.getId())).isZero();
    }

    @Test
    @CardUsed({AetherHub.class, HillGiant.class})
    @DisplayName("Two energy counters pay for two mana abilities")
    void twoEnergyForTwoAbilities() {
        put(new AetherHub());
        put(new AetherHub());
        gd.playerEnergyCounters.put(player.getId(), 2);

        pays(new HillGiant(), "{R}{G}");
    }

    @Test
    @CardUsed(Shock.class)
    @DisplayName("One card in hand is discarded for one mana ability")
    void cardsInHandAreSpentOnce() {
        for (int i = 0; i < 2; i++) {
            Card outlet = new Card();
            outlet.setName("Outlet " + i);
            outlet.setType(CardType.ARTIFACT);
            outlet.addActivatedAbility(new ActivatedAbility(true, null,
                    List.of(new DiscardCardTypeCost(null, null), new AwardManaEffect(ManaColor.RED, 1)),
                    "{T}, Discard a card: Add {R}."));
            put(outlet);
        }
        harness.setHand(player, List.of(new Shock()));

        assertThat(canPay(new HillGiant(), "{R}")).isTrue();
        assertThat(canPay(new HillGiant(), "{R}{R}")).isFalse();

        harness.setHand(player, List.of(new Shock(), new Shock()));

        assertThat(canPay(new HillGiant(), "{R}{R}")).isTrue();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({AncientZiggurat.class, GrizzlyBears.class})
    @DisplayName("Every difficulty casts a creature only mana for creature spells makes castable")
    void castsWithCreatureMana(Difficulty difficulty) {
        put(new AncientZiggurat());
        put(new AncientZiggurat());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player, List.of(new Shock(), bears));

        act(difficulty);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(bears.getId()));
        assertThat(gd.playerManaPools.get(player.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({AncientZiggurat.class, GrizzlyBears.class, Shock.class})
    @DisplayName("The simulated player casts with mana for creature spells what it can pay for")
    void simulatedCast() {
        put(new AncientZiggurat());
        put(new AncientZiggurat());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player, List.of(new Shock(), bears));
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();
        GameData copy = simulator.copyOf(gd);

        List<SimulationAction> casts = simulator.getLegalActions(copy, player.getId()).stream()
                .filter(SimulationAction.BeginCast.class::isInstance).toList();
        assertThat(casts).hasSize(1);
        simulator.applyAction(copy, player.getId(), casts.getFirst());

        assertThat(copy.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(bears.getId()));
    }

    /** Lets the AI take its priority and answer what its cast asks. */
    private void act(Difficulty difficulty) {
        AiDecisionEngine ai = create(difficulty);
        ai.handleEvent(AiDecisionKind.GAME_STATE);
        for (int i = 0; i < 20 && gd.interaction.activeInteraction() != null
                && player.getId().equals(gd.interaction.activeInteraction().decidingPlayerId()); i++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
    }

    private AiDecisionEngine create(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> new EasyAiDecisionEngine(gd.id, player, harness.getGameRegistry(), harness.getGameService(),
                    harness.getGameQueryService(), harness.getBlockLegalityService(), harness.getCombatAttackService(),
                    harness.getGameActionAvailabilityService(), harness.getCastingCostService(),
                    harness.getCastingPermissionService(), harness.getTargetValidationService(),
                    harness.getTargetLegalityService());
            case MEDIUM -> new MediumAiDecisionEngine(gd.id, player, harness.getGameRegistry(),
                    harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case HARD -> {
                HardAiDecisionEngine hard = new HardAiDecisionEngine(gd.id, player, harness.getGameRegistry(),
                        harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                        harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                        harness.getCastingCostService(), harness.getCastingPermissionService(),
                        harness.getTargetValidationService(), harness.getTargetLegalityService());
                hard.setMctsEngine(new com.github.laxika.magicalvibes.ai.simulation.MCTSEngine(
                        HeadlessSimulationContext.getSimulator(), 42L, 25));
                yield hard;
            }
        };
    }
}
