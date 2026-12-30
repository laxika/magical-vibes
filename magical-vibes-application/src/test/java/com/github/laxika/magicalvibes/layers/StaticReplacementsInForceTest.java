package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.a.AshayaSoulOfTheWild;
import com.github.laxika.magicalvibes.cards.b.BenevolentUnicorn;
import com.github.laxika.magicalvibes.cards.b.BloodSun;
import com.github.laxika.magicalvibes.cards.b.BruvacTheGrandiloquent;
import com.github.laxika.magicalvibes.cards.c.ContainmentPriest;
import com.github.laxika.magicalvibes.cards.e.EsixFractalBloom;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.Frogify;
import com.github.laxika.magicalvibes.cards.f.FurnaceOfRath;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.j.JadeMage;
import com.github.laxika.magicalvibes.cards.l.LandEquilibrium;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.MarosGoneNuts;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.s.SylvanScrying;
import com.github.laxika.magicalvibes.cards.z.Zombify;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A static ability that replaces or changes an event does so only while its permanent has it (CR 604.2). */
@CardUsed({AshayaSoulOfTheWild.class, BenevolentUnicorn.class, BloodSun.class, BruvacTheGrandiloquent.class,
        ContainmentPriest.class, EsixFractalBloom.class, Forest.class, Frogify.class, FurnaceOfRath.class,
        GrizzlyBears.class, Humility.class, Island.class, JadeMage.class, LandEquilibrium.class, LightningBolt.class,
        MarosGoneNuts.class, Millstone.class, Opalescence.class, OppositionAgent.class, SylvanScrying.class,
        Zombify.class})
class StaticReplacementsInForceTest extends BaseCardTest {

    private void frogify(Permanent creature) {
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Frogify());
        aura.setAttachedTo(creature.getId());
    }

    /**
     * Nontoken creatures are lands, and lands lose all abilities except mana abilities. Ashaya loses the one that sets its
     * power and toughness too, so a counter keeps it on the battlefield.
     */
    private void creaturesAreLandsWithoutAbilities(Player player) {
        harness.addToBattlefieldAndReturn(player, new AshayaSoulOfTheWild())
                .setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addToBattlefield(player, new BloodSun());
    }

    private void mainPhaseOf(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("An enchantment creature that lost its abilities doesn't replace a land entering")
    void landEntryReplacementEndsWithTheAbility() {
        harness.addToBattlefield(player1, new LandEquilibrium());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Opalescence());
        harness.addToBattlefield(player1, new Humility());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player2, List.of(new Island()));
        mainPhaseOf(player2);

        harness.playLand(player2, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(findPermanents(player2, "Forest")).hasSize(1);
        assertThat(findPermanents(player2, "Island")).hasSize(1);
    }

    @Test
    @DisplayName("An enchantment creature that lost its abilities no longer doubles what doubles")
    void quadruplingEndsWithTheAbility() {
        harness.addToBattlefield(player1, new Opalescence());
        frogify(harness.addToBattlefieldAndReturn(player1, new MarosGoneNuts()));
        harness.addToBattlefield(player1, new FurnaceOfRath());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("A creature that lost its abilities to a static ability doubles no milling")
    void millDoublingEndsWithTheAbility() {
        frogify(harness.addToBattlefieldAndReturn(player1, new BruvacTheGrandiloquent()));
        harness.addToBattlefield(player1, new Millstone());
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A creature that lost its abilities to a static ability offers no copy instead of a token")
    void tokenCopyOfferEndsWithTheAbility() {
        frogify(harness.addToBattlefieldAndReturn(player1, new EsixFractalBloom()));
        harness.addToBattlefield(player1, new JadeMage());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Saproling")).hasSize(1);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities reduces no spell's damage")
    void damageReductionEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new BenevolentUnicorn());
        creaturesAreLandsWithoutAbilities(player1);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities controls no opponent's search")
    void searchControlEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new OppositionAgent());
        creaturesAreLandsWithoutAbilities(player1);
        harness.setHand(player2, List.of(new SylvanScrying()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.setLibrary(player2, List.of(new Island(), new Forest()));
        mainPhaseOf(player2);

        harness.castAndResolveSorcery(player2, 0, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).decidingPlayerId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities exiles no creature entering uncast")
    void uncastExileEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new ContainmentPriest());
        creaturesAreLandsWithoutAbilities(player1);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));
        mainPhaseOf(player2);
        harness.setHand(player2, List.of(new Zombify()));
        harness.addMana(player2, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player2, 0, bears.getId());

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }
}
