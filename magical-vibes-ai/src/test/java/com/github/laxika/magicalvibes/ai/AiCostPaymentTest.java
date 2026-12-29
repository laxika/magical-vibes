package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.a.AetherHub;
import com.github.laxika.magicalvibes.cards.b.BackFromTheBrink;
import com.github.laxika.magicalvibes.cards.b.BasiliskCollar;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.b.BorosSignet;
import com.github.laxika.magicalvibes.cards.d.DemonOfDarkSchemes;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.Greed;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IcyManipulator;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KataraBendingProdigy;
import com.github.laxika.magicalvibes.cards.k.KrrikSonOfYawgmoth;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.m.ManaConfluence;
import com.github.laxika.magicalvibes.cards.m.MoltensteelDragon;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PentadPrism;
import com.github.laxika.magicalvibes.cards.p.PhyrexianTower;
import com.github.laxika.magicalvibes.cards.p.Prismite;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.SuppressionField;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TreasonousOgre;
import com.github.laxika.magicalvibes.cards.v.VintaraSnapper;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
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

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("An AI activates abilities and answers questions by the plan it pays them with")
class AiCostPaymentTest {

    private GameTestHarness harness;
    private Player player;
    private GameData gd;
    private AiManaManager manaManager;
    private AiCostPayment costPayment;

    @BeforeEach
    void mainPhase() {
        harness = new GameTestHarness();
        player = harness.getPlayer1();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(player, List.of());
        harness.setHand(harness.getPlayer2(), List.of());
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService(),
                harness.getGameActionAvailabilityService().manaSpendRules());
        costPayment = new AiCostPayment(manaManager, harness.getGameQueryService(),
                harness.getValidTargetService());
    }

    private Permanent put(Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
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

    private AiCostPayment.AbilityPlan plan(Permanent source, UUID targetId) {
        ActivatedAbility ability = harness.getGameActionAvailabilityService().potentialManaService()
                .activatedAbilitiesFor(gd, source, source.getCard()).getFirst();
        return costPayment.planAbility(gd, player.getId(), source, ability, 0, targetId);
    }

    /** Pays for the first ability of {@code source} by its plan and activates it. */
    private void activates(Permanent source, UUID targetId) {
        AiCostPayment.AbilityPlan plan = plan(source, targetId);
        assertThat(plan).isNotNull();
        assertThat(costPayment.pay(plan, activating())).isEqualTo(PaymentResult.PAID);
        harness.activateAbility(player, gd.playerBattlefields.get(player.getId()).indexOf(source), null, targetId);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isZero();
    }

    private boolean pays(String manaCost, PaymentWorth worth) {
        return manaManager.canPay(gd, player.getId(),
                new ManaBill(new ManaCost(manaCost), new ManaPaidFor.ResolutionCost(), worth));
    }

    @Test
    @CardUsed({PentadPrism.class, ShivanDragon.class})
    @DisplayName("A counter is removed for the mana of an ability")
    void counterPaysForAnAbility() {
        Permanent dragon = put(new ShivanDragon());
        Permanent prism = put(new PentadPrism());
        prism.setCounterCount(CounterType.CHARGE, 1);

        activates(dragon, null);

        assertThat(prism.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @CardUsed({Prismite.class, Forest.class, ShivanDragon.class})
    @DisplayName("An ability that costs mana turns other mana into the color an ability needs")
    void converterPaysForAnAbility() {
        Permanent dragon = put(new ShivanDragon());
        put(new Prismite());
        put(new Forest());
        put(new Forest());

        activates(dragon, null);
    }

    @Test
    @CardUsed({TreasonousOgre.class, BloodPet.class, PhyrexianTower.class, ShivanDragon.class})
    @DisplayName("Neither life nor a creature is given up for an ability, though each would be for a spell")
    void noLifeOrCreatureForAnAbility() {
        Permanent dragon = put(new ShivanDragon());
        put(new TreasonousOgre());
        put(new BloodPet());
        put(new PhyrexianTower());

        assertThat(plan(dragon, null)).isNull();
        assertThat(pays("{R}", PaymentWorth.ABILITY)).isFalse();
        assertThat(pays("{R}", PaymentWorth.ofSpell(1))).isTrue();
        assertThat(pays("{B}", PaymentWorth.ABILITY)).isFalse();
        assertThat(pays("{B}", PaymentWorth.ofSpell(3))).isTrue();
    }

    @Test
    @CardUsed({ManaConfluence.class, ShivanDragon.class})
    @DisplayName("The life that tapping a land takes is paid for an ability, not for an X")
    void lifeForTappingALand() {
        Permanent dragon = put(new ShivanDragon());
        put(new ManaConfluence());

        assertThat(plan(dragon, null)).isNotNull();
        assertThat(pays("{R}", PaymentWorth.ONLY_TAPS)).isFalse();
    }

    @Test
    @CardUsed({PentadPrism.class, Forest.class})
    @DisplayName("A payment worth only taps leaves counters alone")
    void onlyTaps() {
        put(new Forest());
        put(new PentadPrism()).setCounterCount(CounterType.CHARGE, 1);

        assertThat(pays("{1}", PaymentWorth.ONLY_TAPS)).isTrue();
        assertThat(pays("{2}", PaymentWorth.ONLY_TAPS)).isFalse();
        assertThat(pays("{2}", PaymentWorth.ABILITY)).isTrue();
    }

    @Test
    @CardUsed({IcyManipulator.class, LotusPetal.class, Forest.class})
    @DisplayName("The target of an ability isn't sacrificed for its mana")
    void targetIsKept() {
        Permanent icy = put(new IcyManipulator());
        Permanent petal = put(new LotusPetal());

        assertThat(plan(icy, petal.getId())).isNull();

        Permanent forest = put(new Forest());
        activates(icy, petal.getId());
        assertThat(forest.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player.getId())).contains(petal);
    }

    @Test
    @CardUsed({LlanowarElves.class, IcyManipulator.class})
    @DisplayName("A permanent the ability targets still gives the mana it is tapped for")
    void targetIsTappedForMana() {
        Permanent icy = put(new IcyManipulator());
        Permanent elves = put(new LlanowarElves());

        activates(icy, elves.getId());

        assertThat(elves.isTapped()).isTrue();
    }

    @Test
    @CardUsed({BasiliskCollar.class, VintaraSnapper.class, Forest.class})
    @DisplayName("Tapping the last lands for equip leaves its target legal, though it has shroud by then")
    void lastLandsPayForEquip() {
        Permanent collar = put(new BasiliskCollar());
        Permanent snapper = put(new VintaraSnapper());
        put(new Forest());
        put(new Forest());

        activates(collar, snapper.getId());
    }

    @Test
    @CardUsed({IcyManipulator.class, VintaraSnapper.class, ManaConfluence.class})
    @DisplayName("An ability isn't paid for when a tap that can't be reversed gives its target shroud")
    void irreversibleTapMakesTargetIllegal() {
        Permanent icy = put(new IcyManipulator());
        Permanent snapper = put(new VintaraSnapper());
        put(new ManaConfluence());
        AiCostPayment.AbilityPlan plan = plan(icy, snapper.getId());
        assertThat(plan).isNotNull();

        assertThat(costPayment.pay(plan, activating())).isEqualTo(PaymentResult.UNPAID);
    }

    @Test
    @CardUsed({IcyManipulator.class, Mountain.class})
    @DisplayName("An ability can target its own source")
    void targetsItsSource() {
        Permanent icy = put(new IcyManipulator());
        put(new Mountain());

        assertThat(plan(icy, icy.getId())).isNotNull();
    }

    @Test
    @CardUsed({MoltensteelDragon.class, Mountain.class})
    @DisplayName("Phyrexian mana is paid with life only when no source pays it, and never with the last")
    void phyrexianMana() {
        Permanent dragon = put(new MoltensteelDragon());
        harness.setLife(player, 2);
        assertThat(plan(dragon, null)).isNull();

        harness.setLife(player, 3);
        assertThat(plan(dragon, null)).isNotNull();

        Permanent mountain = put(new Mountain());
        assertThat(costPayment.pay(plan(dragon, null), activating())).isEqualTo(PaymentResult.PAID);
        assertThat(mountain.isTapped()).isTrue();
    }

    @Test
    @CardUsed({Greed.class, KrrikSonOfYawgmoth.class, Swamp.class})
    @DisplayName("Life for black mana counts beside the life the ability's other costs take, and never takes the last")
    void lifeForManaBesidesALifeCost() {
        Permanent greed = put(new Greed());
        put(new KrrikSonOfYawgmoth());
        harness.setLife(player, 3);
        assertThat(plan(greed, null)).isNull();
        harness.setLife(player, 4);
        assertThat(plan(greed, null)).isNull();

        harness.setLife(player, 5);
        activates(greed, null);
        harness.assertLife(player, 1);

        gd.stack.clear();
        harness.setLife(player, 3);
        put(new Swamp());
        activates(greed, null);
        harness.assertLife(player, 1);
    }

    @Test
    @CardUsed({KataraBendingProdigy.class, LlanowarElves.class, GrizzlyBears.class, Island.class})
    @DisplayName("A permanent tapped to waterbend gives no mana for the same cost")
    void waterbendDoesNotCountASourceTwice() {
        Permanent katara = put(new KataraBendingProdigy());
        put(new LlanowarElves());
        put(new GrizzlyBears());
        put(new Island());
        put(new Island());
        assertThat(plan(katara, null)).isNull();

        put(new Island());
        assertThat(plan(katara, null)).isNotNull();
    }

    @Test
    @CardUsed({KataraBendingProdigy.class, SuppressionField.class, GrizzlyBears.class, Island.class})
    @DisplayName("What an effect adds to an ability's cost is paid by the plan too")
    void taxOnAnAbilityWithoutManaCost() {
        Permanent katara = put(new KataraBendingProdigy());
        harness.addToBattlefield(harness.getPlayer2(), new SuppressionField());
        for (int i = 0; i < 6; i++) {
            put(new GrizzlyBears());
        }
        assertThat(plan(katara, null)).isNull();

        put(new Island());
        put(new Island());
        assertThat(plan(katara, null)).isNotNull();
    }

    @Test
    @CardUsed({BackFromTheBrink.class, GrizzlyBears.class, Forest.class})
    @DisplayName("The mana cost of the card exiled for an ability is part of what the plan pays")
    void manaCostOfTheExiledCard() {
        Permanent brink = put(new BackFromTheBrink());
        harness.setGraveyard(player, List.of(new GrizzlyBears()));
        put(new Forest());
        assertThat(plan(brink, null)).isNull();

        put(new Forest());
        AiCostPayment.AbilityPlan plan = plan(brink, null);
        assertThat(plan).isNotNull();
        assertThat(costPayment.pay(plan, activating())).isEqualTo(PaymentResult.PAID);
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @CardUsed({BorosSignet.class, Island.class, Forest.class})
    @DisplayName("A repeated cost is paid as often as the sources give mana for it")
    void paysTheMost() {
        put(new BorosSignet());
        put(new Island());
        put(new Forest());

        assertThat(costPayment.payMost(gd, player.getId(), 5, AiCostPayment.repeated("{1}{W}",
                new ManaPaidFor.ResolutionCost(), PaymentWorth.ABILITY), activating())).isEqualTo(PaymentResult.PAID);
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @CardUsed(Forest.class)
    @DisplayName("Nothing is tapped for a bill that can't be paid")
    void tapsNothingForWhatItCannotPay() {
        Permanent forest = put(new Forest());

        assertThat(costPayment.payMost(gd, player.getId(), 5, AiCostPayment.repeated("{2}",
                new ManaPaidFor.ResolutionCost(), PaymentWorth.ABILITY), activating())).isEqualTo(PaymentResult.UNPAID);
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @CardUsed({Forest.class, Mountain.class})
    @DisplayName("Permanents a bill excludes give no mana")
    void excludedPermanents() {
        Permanent forest = put(new Forest());
        put(new Mountain());
        ManaBill bill = new ManaBill(new ManaCost("{2}"), new ManaPaidFor.CombatCost(), PaymentWorth.ABILITY);

        assertThat(manaManager.canPay(gd, player.getId(), bill)).isTrue();
        assertThat(manaManager.canPay(gd, player.getId(), bill.excluding(Set.of(forest.getId())))).isFalse();
    }

    @Test
    @CardUsed({ManaConfluence.class})
    @DisplayName("Life paid besides the mana isn't spent on mana as well")
    void lifeBesidesTheMana() {
        put(new ManaConfluence());
        harness.setLife(player, 4);
        ManaBill bill = new ManaBill(new ManaCost("{1}"), new ManaPaidFor.ResolutionCost(), PaymentWorth.ofSpell(5));

        assertThat(manaManager.canPay(gd, player.getId(), bill.besidesLife(2))).isTrue();
        assertThat(manaManager.canPay(gd, player.getId(), bill.besidesLife(3))).isFalse();
    }

    @Test
    @CardUsed({DemonOfDarkSchemes.class, AetherHub.class, Island.class, Swamp.class, GrizzlyBears.class})
    @DisplayName("Energy an ability costs isn't spent on its mana")
    void energyIsKeptForTheAbility() {
        Permanent demon = put(new DemonOfDarkSchemes());
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player, List.of(bears));
        gd.playerEnergyCounters.put(player.getId(), 4);
        put(new AetherHub());
        put(new Island());
        put(new Island());
        assertThat(plan(demon, bears.getId())).isNull();

        put(new Swamp());
        assertThat(plan(demon, bears.getId())).isNotNull();
    }
}
