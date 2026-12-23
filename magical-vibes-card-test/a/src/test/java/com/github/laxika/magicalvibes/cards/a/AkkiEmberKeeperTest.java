package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.b.BludgeonBrawl;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.b.BronzeCudgels;
import com.github.laxika.magicalvibes.cards.f.Farewell;
import com.github.laxika.magicalvibes.cards.p.PlanarCleansing;
import com.github.laxika.magicalvibes.cards.s.ShortCircuit;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AkkiEmberKeeper.class, GrizzlyBears.class, Murder.class,
        AssassinsInk.class, BronzeCudgels.class, ShortCircuit.class, PlanarCleansing.class, Farewell.class})
class AkkiEmberKeeperTest extends BaseCardTest {

    @Test
    @DisplayName("A modified nontoken creature dying creates a colorless Spirit")
    void modifiedNontokenCreatureDyingCreatesSpirit() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var modifiedBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        modifiedBears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        killWithMurder(player2, modifiedBears.getId());

        var spirits = findPermanents(player1, "Spirit");
        assertThat(spirits).hasSize(1);
        assertThat(spirits.getFirst().getCard().getColor()).isNull();
        assertThat(spirits.getFirst().getCard().getSubtypes()).contains(CardSubtype.SPIRIT);
        assertThat(spirits.getFirst().getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, spirits.getFirst())).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, spirits.getFirst())).isEqualTo(1);
    }

    @Test
    @DisplayName("Akki Ember-Keeper dying while modified creates a colorless Spirit")
    void modifiedAkkiEmberKeeperDyingCreatesSpirit() {
        var keeper = harness.addToBattlefieldAndReturn(player1, new AkkiEmberKeeper());
        keeper.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        killWithMurder(player2, keeper.getId());

        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
    }

    @Test
    @DisplayName("An unmodified nontoken creature dying does not create a Spirit")
    void unmodifiedNontokenCreatureDyingDoesNotCreateSpirit() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        killWithMurder(player2, bears.getId());

        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A token creature dying does not create a Spirit")
    void tokenCreatureDyingDoesNotCreateSpirit() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        Card token = new Card();
        token.setName("Bear Token");
        token.setType(CardType.CREATURE);
        token.setManaCost("");
        token.setToken(true);
        token.setColor(CardColor.GREEN);
        token.setPower(2);
        token.setToughness(2);
        token.setSubtypes(List.of(CardSubtype.BEAR));
        harness.addToBattlefield(player1, token);

        killWithMurder(player2, harness.getPermanentId(player1, "Bear Token"));

        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent's modified creature dying does not create a Spirit")
    void opponentsModifiedCreatureDyingDoesNotCreateSpirit() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var modifiedBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        modifiedBears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        killWithMurder(player1, modifiedBears.getId());

        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A modified token copy of Akki Ember-Keeper dying does not create a Spirit")
    void modifiedTokenCopyDyingDoesNotCreateSpirit() {
        Card tokenCopy = new AkkiEmberKeeper().createRuntimeCopyWithNewId();
        tokenCopy.setToken(true);
        var keeper = harness.addToBattlefieldAndReturn(player1, tokenCopy);
        keeper.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        killWithInk(player2, keeper.getId());

        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Another modified creature token you control dying does not create a Spirit")
    void modifiedTokenAllyDyingDoesNotCreateSpirit() {
        var firstKeeper = harness.addToBattlefieldAndReturn(player1, new AkkiEmberKeeper());
        firstKeeper.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        killWithInk(player2, firstKeeper.getId());
        var ally = findPermanents(player1, "Spirit").getFirst();
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        ally.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        killWithInk(player2, ally.getId());

        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Akki Ember-Keeper dying while unmodified does not create a Spirit")
    void unmodifiedKeeperDyingDoesNotCreateSpirit() {
        var keeper = harness.addToBattlefieldAndReturn(player1, new AkkiEmberKeeper());

        killWithInk(player2, keeper.getId());

        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @DisplayName("An Aura makes the dying creature modified only if the creature's controller controls the Aura")
    void auraModificationUsesAuraControllerAtDeath(boolean opponentsAura) {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var keeper = harness.addToBattlefieldAndReturn(player1, new AkkiEmberKeeper());
        var aura = harness.addToBattlefieldAndReturn(opponentsAura ? player2 : player1, new ShortCircuit());
        aura.setAttachedTo(keeper.getId());

        killWithInk(player2, keeper.getId());

        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
        assertThat(findPermanents(player1, "Spirit")).hasSize(opponentsAura ? 0 : 2);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @DisplayName("An Equipment makes the dying creature modified no matter who controls the Equipment")
    void equipmentModifiesKeeperRegardlessOfEquipmentController(boolean opponentsEquipment) {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var keeper = harness.addToBattlefieldAndReturn(player1, new AkkiEmberKeeper());
        var equipment = harness.addToBattlefieldAndReturn(
                opponentsEquipment ? player2 : player1, new BronzeCudgels());
        equipment.setAttachedTo(keeper.getId());

        killWithInk(player2, keeper.getId());

        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
        assertThat(findPermanents(player1, "Spirit")).hasSize(2);
    }

    @Test
    @DisplayName("A counter that doesn't change power or toughness still makes a creature modified")
    void counterThatDoesNotBoostPowerOrToughnessStillModifiesCreature() {
        var keeper = harness.addToBattlefieldAndReturn(player1, new AkkiEmberKeeper());
        keeper.setCounterCount(CounterType.CHARGE, 1);

        killWithInk(player2, keeper.getId());

        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
    }

    @Test
    @DisplayName("Creatures destroyed together with their Aura, their Equipment and Akki Ember-Keeper each create a Spirit")
    void creaturesDestroyedTogetherWithTheirModificationsEachCreateSpirit() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var enchantedBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        var equippedBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new ShortCircuit()).setAttachedTo(enchantedBears.getId());
        harness.addToBattlefieldAndReturn(player1, new BronzeCudgels()).setAttachedTo(equippedBears.getId());

        harness.castFromHand(player1, new PlanarCleansing(), "{3}{W}{W}{W}");
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Akki Ember-Keeper");
        assertThat(findPermanents(player1, "Spirit")).hasSize(2);
    }

    @Test
    @DisplayName("A creature destroyed together with an opponent's Aura on it does not create a Spirit")
    void creatureDestroyedTogetherWithOpponentsAuraDoesNotCreateSpirit() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player2, new ShortCircuit()).setAttachedTo(bears.getId());

        harness.castFromHand(player1, new PlanarCleansing(), "{3}{W}{W}{W}");
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    @Test
    @DisplayName("A modified creature being exiled does not create a Spirit")
    void modifiedCreatureBeingExiledDoesNotCreateSpirit() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setHand(player1, List.of(new Farewell()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castModalSorceryWithModes(player1, 0, 1, 4, new int[]{1}, List.of(), null);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    private void killWithInk(Player caster, UUID targetId) {
        harness.forceActivePlayer(caster);
        harness.setHand(caster, List.of(new AssassinsInk()));
        harness.addMana(caster, ManaColor.BLACK, 2);
        harness.addMana(caster, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(caster, 0, targetId);
        harness.passBothPriorities();
    }

    private void killWithMurder(Player caster, UUID targetId) {
        harness.forceActivePlayer(caster);
        harness.setHand(caster, List.of(new Murder()));
        harness.addMana(caster, ManaColor.BLACK, 2);
        harness.addMana(caster, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(caster, 0, targetId);
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({AkkiEmberKeeper.class, GrizzlyBears.class, AkromasVengeance.class, BludgeonBrawl.class, MindStone.class})
    @DisplayName("A creature equipped by an artifact that Bludgeon Brawl made an Equipment was modified when both die together")
    void equippedByEffectAndDyingTogetherWasModified() {
        harness.addToBattlefield(player1, new AkkiEmberKeeper());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new BludgeonBrawl());
        Permanent stone = harness.addToBattlefieldAndReturn(player1, new MindStone());
        stone.setAttachedTo(bears.getId());

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new AkromasVengeance(), "{4}{W}{W}");
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Mind Stone");
        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
    }
}
