package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.c.CollectiveEffort;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.m.MoxSapphire;
import com.github.laxika.magicalvibes.cards.r.RemoteIsle;
import com.github.laxika.magicalvibes.cards.d.DisruptionProtocol;
import com.github.laxika.magicalvibes.cards.a.AncientTomb;
import com.github.laxika.magicalvibes.cards.f.FearOfExposure;
import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.a.ApprenticeWizard;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.a.AzoriusSignet;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.b.BorosSignet;
import com.github.laxika.magicalvibes.cards.c.ChromaticStar;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HeritageDruid;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.m.ManaConfluence;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PentadPrism;
import com.github.laxika.magicalvibes.cards.p.PhyrexianTower;
import com.github.laxika.magicalvibes.cards.p.Prismite;
import com.github.laxika.magicalvibes.cards.t.TreasonousOgre;
import com.github.laxika.magicalvibes.cards.w.Workhorse;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaDue;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.ManaPool;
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
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("An AI pays for its spells with every mana ability it plans with")
class AiManaAbilityPaymentTest {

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

    private boolean onBattlefield(Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).contains(permanent);
    }

    private ManaDue due(String cost) {
        return manaManager.dueFor(gd, player.getId(), new HillGiant(), new ManaCost(cost), 0, 0);
    }

    private boolean canPay(String cost) {
        return manaManager.canPay(gd, player.getId(), due(cost), Set.of());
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

    /** Asserts that the AI finds {@code cost} payable, and that its payment leaves its pool with just that mana. */
    private void pays(String cost) {
        assertThat(canPay(cost)).isTrue();
        assertThat(manaManager.tapSourcesPaying(gd, player.getId(), due(cost), activating(), Set.of())).isTrue();
        ManaPool pool = gd.playerManaPools.get(player.getId());
        assertThat(new ManaCost(cost).canPay(pool)).isTrue();
        assertThat(pool.getTotal()).isEqualTo(new ManaCost(cost).getManaValue());
    }

    private void paysNothing(String cost) {
        assertThat(canPay(cost)).isFalse();
        assertThat(manaManager.tapSourcesPaying(gd, player.getId(), due(cost), activating(), Set.of())).isFalse();
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isZero();
        assertThat(gd.playerBattlefields.get(player.getId())).noneMatch(Permanent::isTapped);
    }

    @Test
    @CardUsed({Island.class, BorosSignet.class})
    @DisplayName("A Signet turns another source's mana into the colors a spell needs")
    void signet() {
        put(new Island());
        put(new BorosSignet());

        pays("{R}{W}");
    }

    @Test
    @CardUsed({Island.class, BorosSignet.class})
    @DisplayName("The mana a Signet costs doesn't pay for the spell too")
    void signetCostsMana() {
        put(new Island());
        put(new BorosSignet());

        paysNothing("{1}{R}{W}");
    }

    @Test
    @CardUsed({BorosSignet.class})
    @DisplayName("Signets alone make no mana")
    void signetsAlone() {
        put(new BorosSignet());
        put(new BorosSignet());

        paysNothing("{R}");
    }

    @Test
    @CardUsed({Island.class, AzoriusSignet.class, BorosSignet.class})
    @DisplayName("One Signet's mana pays for another")
    void signetPaysForSignet() {
        put(new Island());
        put(new AzoriusSignet());
        put(new BorosSignet());

        pays("{U}{R}{W}");
    }

    @Test
    @CardUsed({Mountain.class, Forest.class, AzoriusSignet.class})
    @DisplayName("A Signet is paid with the mana the spell doesn't need")
    void signetSparesTheColorTheSpellNeeds() {
        put(new Mountain());
        put(new Forest());
        put(new AzoriusSignet());

        pays("{U}{W}{R}");
    }

    @Test
    @CardUsed({Prismite.class, Forest.class})
    @DisplayName("An ability without {T} that costs mana gives mana of the color a spell needs, a summoning-sick creature's too")
    void filterWithoutTap() {
        put(new Prismite()).setSummoningSick(true);
        put(new Forest());
        put(new Forest());

        pays("{R}");
    }

    @Test
    @CardUsed({ApprenticeWizard.class, Island.class})
    @DisplayName("A summoning-sick creature's ability with {T} gives no mana")
    void summoningSickFilter() {
        put(new Island());
        Permanent wizard = put(new ApprenticeWizard());
        wizard.setSummoningSick(true);
        paysNothing("{3}");

        wizard.setSummoningSick(false);
        pays("{3}");
    }

    @Test
    @CardUsed(PentadPrism.class)
    @DisplayName("An ability that removes a counter is used once for each counter")
    void countersWithoutTap() {
        Permanent prism = put(new PentadPrism(), CounterType.CHARGE, 2);
        paysNothing("{2}{R}");

        pays("{R}{G}");
        assertThat(prism.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @CardUsed(Workhorse.class)
    @DisplayName("A creature keeps the +1/+1 counter it needs to live")
    void keepsTheLastCounter() {
        put(new Workhorse(), CounterType.PLUS_ONE_PLUS_ONE, 4);

        assertThat(canPay("{4}")).isFalse();
        assertThat(canPay("{3}")).isTrue();
    }

    @Test
    @CardUsed({PentadPrism.class, Forest.class})
    @DisplayName("Lands are tapped before counters are removed")
    void landsBeforeCounters() {
        Permanent prism = put(new PentadPrism(), CounterType.CHARGE, 2);
        put(new Forest());
        put(new Forest());

        pays("{1}{G}");
        assertThat(prism.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
    }

    @Test
    @CardUsed({LotusPetal.class, Forest.class})
    @DisplayName("Lands are tapped before an artifact is sacrificed")
    void landsBeforeOneShots() {
        Permanent petal = put(new LotusPetal());
        put(new Forest());
        put(new Forest());

        pays("{1}{G}");
        assertThat(onBattlefield(petal)).isTrue();
    }

    @Test
    @CardUsed({BloodPet.class, Forest.class})
    @DisplayName("A creature is sacrificed for mana only when nothing else pays")
    void sacrificesACreatureLast() {
        Permanent pet = put(new BloodPet());
        put(new Forest());
        put(new Forest());
        pays("{2}");
        assertThat(onBattlefield(pet)).isTrue();

        gd.playerManaPools.get(player.getId()).clear();
        gd.playerBattlefields.get(player.getId()).forEach(Permanent::untap);
        pays("{2}{B}");
        assertThat(onBattlefield(pet)).isFalse();
    }

    @Test
    @CardUsed({BloodPet.class, LlanowarElves.class})
    @DisplayName("A creature isn't sacrificed for a spell of no greater mana value")
    void sacrificesNoCreatureForASmallSpell() {
        put(new BloodPet());

        assertThat(manaManager.canPay(gd, player.getId(),
                manaManager.dueFor(gd, player.getId(), new LlanowarElves(), new ManaCost("{B}"), 0, 0), Set.of()))
                .isFalse();
    }

    @Test
    @CardUsed({AshnodsAltar.class, GrizzlyBears.class})
    @DisplayName("Nothing is fed to a sacrifice outlet")
    void feedsNoOutlet() {
        put(new AshnodsAltar());
        put(new GrizzlyBears());

        paysNothing("{2}");
    }

    @Test
    @CardUsed(TreasonousOgre.class)
    @DisplayName("Life is paid for mana as often as it lasts, never the last of it")
    void paysLifeButNotTheLast() {
        put(new TreasonousOgre());
        harness.setLife(player, 7);
        assertThat(canPay("{2}{R}")).isFalse();

        pays("{R}{R}");
        assertThat(gd.getLife(player.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed(TreasonousOgre.class)
    @DisplayName("Mana abilities leave the life the spell itself takes")
    void leavesTheLifeTheSpellTakes() {
        put(new TreasonousOgre());
        harness.setLife(player, 7);

        assertThat(manaManager.canPay(gd, player.getId(), due("{R}{R}").besidesLife(1), Set.of())).isFalse();
        assertThat(manaManager.canPay(gd, player.getId(), due("{R}").besidesLife(3), Set.of())).isTrue();
        assertThat(manaManager.canPay(gd, player.getId(), due("{R}").besidesLife(4), Set.of())).isFalse();
    }

    @Test
    @CardUsed(ManaConfluence.class)
    @DisplayName("A land that costs the last life isn't tapped")
    void sparesTheLastLife() {
        put(new ManaConfluence());
        harness.setLife(player, 1);
        paysNothing("{R}");

        harness.setLife(player, 2);
        pays("{R}");
    }

    @Test
    @CardUsed({ManaConfluence.class, BorosSignet.class, Forest.class})
    @DisplayName("Mana is turned into another color rather than life paid for it")
    void filtersRatherThanPaysLife() {
        put(new ManaConfluence());
        put(new Forest());
        put(new Forest());
        put(new BorosSignet());
        int life = gd.getLife(player.getId());

        pays("{1}{R}");
        assertThat(gd.getLife(player.getId())).isEqualTo(life);
    }

    @Test
    @CardUsed({ChromaticStar.class, Forest.class})
    @DisplayName("An artifact is sacrificed for an ability that costs mana, {T} and itself")
    void chromaticStar() {
        put(new Forest());
        Permanent star = put(new ChromaticStar());

        pays("{R}");
        assertThat(onBattlefield(star)).isFalse();
    }

    @Test
    @CardUsed({HeritageDruid.class, LlanowarElves.class})
    @DisplayName("Creatures tapped for a mana ability's cost give no mana of their own")
    void heritageDruid() {
        put(new HeritageDruid()).setSummoningSick(true);
        put(new LlanowarElves()).setSummoningSick(true);
        put(new LlanowarElves());
        assertThat(canPay("{3}{G}")).isFalse();
        assertThat(canPay("{2}{G}")).isTrue();
    }

    @Test
    @CardUsed({PhyrexianTower.class, GrizzlyBears.class, Mountain.class})
    @DisplayName("A land that sacrifices a creature is tapped for its other mana when that is enough")
    void towerSparesTheCreature() {
        Permanent bears = put(new GrizzlyBears());
        put(new PhyrexianTower());
        put(new Mountain());

        pays("{1}{R}");
        assertThat(onBattlefield(bears)).isTrue();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({FearOfExposure.class, Forest.class})
    @DisplayName("No difficulty casts a spell whose cost could only tap the lands its mana needs")
    void castsNothingTappingTheLandsItsManaNeeds(Difficulty difficulty) {
        for (int forest = 0; forest < 4; forest++) {
            put(new Forest());
        }
        FearOfExposure fear = new FearOfExposure();
        harness.setHand(player, List.of(fear));

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            AiDecisionEngine ai = act(difficulty);

            assertThat(ai.wasGivenUp(gd, fear)).isFalse();
            assertThat(watcher.recentRejections()).isEmpty();
        } finally {
            watcher.uninstall();
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player.getId())).containsExactly(fear);
        assertThat(gd.playerBattlefields.get(player.getId())).noneMatch(Permanent::isTapped);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({FearOfExposure.class, AncientTomb.class, Forest.class})
    @DisplayName("Every difficulty taps for a cost the lands that leave enough mana for the spell")
    void tapsForACostTheLandsThatLeaveEnoughMana(Difficulty difficulty) {
        put(new AncientTomb());
        for (int forest = 0; forest < 3; forest++) {
            put(new Forest());
        }
        FearOfExposure fear = new FearOfExposure();
        harness.setHand(player, List.of(fear));

        act(difficulty);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(fear.getId()));
        assertThat(gd.playerBattlefields.get(player.getId())).allMatch(Permanent::isTapped);
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isZero();
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({CollectiveEffort.class, Plains.class, ShivanDragon.class})
    @DisplayName("Every difficulty casts a spell with a tapping escalate cost for one mode when it has no creature to tap")
    void castsATappingEscalateSpellForOneMode(Difficulty difficulty) {
        for (int plains = 0; plains < 3; plains++) {
            put(new Plains());
        }
        harness.addToBattlefield(harness.getPlayer2(), new ShivanDragon());
        CollectiveEffort effort = new CollectiveEffort();
        harness.setHand(player, List.of(effort));

        act(difficulty);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(effort.getId()));
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({DisruptionProtocol.class, MoxSapphire.class, Island.class, Forest.class, ShivanDragon.class})
    @DisplayName("Hard AI pays mana instead of tapping an artifact whose mana its spell needs")
    void paysManaInsteadOfTappingTheArtifactItsManaNeeds() {
        put(new MoxSapphire());
        put(new Island());
        put(new Forest());
        DisruptionProtocol protocol = new DisruptionProtocol();
        harness.setHand(player, List.of(protocol));
        Player opponent = harness.getPlayer2();
        harness.forceActivePlayer(opponent);
        harness.setHand(opponent, List.of(new ShivanDragon()));
        harness.addMana(opponent, ManaColor.RED, 6);
        harness.castCreature(opponent, 0);
        harness.passPriority(opponent);

        act(Difficulty.HARD);

        assertThat(gd.stack).extracting(entry -> entry.getCard().getId()).contains(protocol.getId());
        assertThat(gd.playerBattlefields.get(player.getId())).allMatch(Permanent::isTapped);
    }

    @ParameterizedTest
    @EnumSource
    @CardUsed({Island.class, BorosSignet.class, HillGiant.class, Mountain.class})
    @DisplayName("Every difficulty casts a creature only a Signet makes castable")
    void castsWithASignet(Difficulty difficulty) {
        put(new Island());
        put(new Island());
        put(new Island());
        put(new BorosSignet());
        HillGiant giant = new HillGiant();
        harness.setHand(player, List.of(giant));

        act(difficulty);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(giant.getId()));
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({PhyrexianTower.class, GrizzlyBears.class, LlanowarElves.class, HillGiant.class, Mountain.class})
    @DisplayName("The simulated player answers what a mana ability asks during a payment, then pays")
    void simulatedPaymentGoesOnAfterAQuestion() {
        put(new PhyrexianTower());
        put(new GrizzlyBears());
        put(new LlanowarElves()).setSummoningSick(true);
        put(new Mountain());
        put(new Mountain());
        HillGiant giant = new HillGiant();
        harness.setHand(player, List.of(giant));
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();

        GameData copy = simulator.copyOf(gd);
        SimulationAction cast = simulator.getLegalActions(copy, player.getId()).stream()
                .filter(SimulationAction.BeginCast.class::isInstance).findFirst().orElseThrow();
        simulator.applyAction(copy, player.getId(), cast);

        assertThat(copy.interaction.activeInteraction()).isNull();
        assertThat(copy.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(giant.getId()));
        assertThat(copy.playerBattlefields.get(player.getId())).extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Phyrexian Tower", "Grizzly Bears", "Mountain", "Mountain");
    }

    @Test
    @CardUsed({MoxSapphire.class, RemoteIsle.class})
    @DisplayName("Mana comes from a source a tap cost can't take when another that makes the same mana is one it can")
    void tapsForManaTheSourceACostCannotTap() {
        Permanent mox = put(new MoxSapphire());
        Permanent isle = put(new RemoteIsle());

        assertThat(canPayTapping("{U}", 1, mox)).isTrue();
        assertThat(canPayTapping("{U}", 1, isle)).isTrue();
        assertThat(canPayTapping("{U}", 2, mox, isle)).isFalse();
        assertThat(canPayTapping("{U}{U}", 1, mox)).isFalse();
    }

    private boolean canPayTapping(String cost, int count, Permanent... candidates) {
        return manaManager.canPayTapping(gd, player.getId(), due(cost), Set.of(), count,
                Stream.of(candidates).map(Permanent::getId).toList());
    }

    /** Lets the AI take its priority and answer what its cast asks. */
    private AiDecisionEngine act(Difficulty difficulty) {
        AiDecisionEngine ai = create(difficulty);
        ai.handleEvent(AiDecisionKind.GAME_STATE);
        for (int i = 0; i < 20 && gd.interaction.activeInteraction() != null
                && player.getId().equals(gd.interaction.activeInteraction().decidingPlayerId()); i++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
        return ai;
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
