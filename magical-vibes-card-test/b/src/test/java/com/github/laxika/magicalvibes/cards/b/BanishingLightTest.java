package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AjaniCallerOfThePride;
import com.github.laxika.magicalvibes.cards.d.DragonFodder;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FlickerOfFate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HistoryOfBenalia;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BanishingLight.class, Forest.class, GrizzlyBears.class, Naturalize.class})
class BanishingLightTest extends BaseCardTest {

    private void setUpCast() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new BanishingLight()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    private void castAndResolve(UUID targetId) {
        setUpCast();
        harness.castEnchantment(player1, 0, targetId);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("ETB exiles target nonland permanent an opponent controls")
    void etbExilesOpponentPermanent() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        castAndResolve(bearsId);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Grizzly Bears"));
        assertThat(gd.exileReturnOnPermanentLeave).isNotEmpty();
    }

    @Test
    @DisplayName("Exiled card returns when Banishing Light is destroyed")
    void exiledCardReturnsWhenSourceDestroyed() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        castAndResolve(bearsId);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.setHand(player2, List.of(new Naturalize()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        UUID banishingLightId = harness.getPermanentId(player1, "Banishing Light");
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, banishingLightId);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Grizzly Bears"));
        assertThat(gd.exileReturnOnPermanentLeave).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        harness.addToBattlefield(player2, new Forest());
        UUID forestId = harness.getPermanentId(player2, "Forest");
        setUpCast();

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, forestId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a permanent the caster controls")
    void cannotTargetOwnPermanent() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        UUID ownBearsId = harness.getPermanentId(player1, "Grizzly Bears");
        setUpCast();

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, ownBearsId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Leaving before the enters trigger resolves prevents exile")
    void sourceDestroyedBeforeTriggerResolves() {
        UUID bearsId = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
        setUpCast();
        harness.castEnchantment(player1, 0, bearsId);
        harness.passBothPriorities();

        UUID lightId = harness.getPermanentId(player1, "Banishing Light");
        harness.setHand(player1, List.of(new Naturalize()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, lightId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Banishing Light");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can exile an opposing enchantment")
    void exilesOpponentEnchantment() {
        UUID opposingLightId = harness.addToBattlefieldAndReturn(player2, new BanishingLight()).getId();
        castAndResolve(opposingLightId);

        harness.assertNotOnBattlefield(player2, "Banishing Light");
        harness.assertOnBattlefield(player1, "Banishing Light");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Banishing Light"));
    }

    @Test
    @CardUsed({FlickerOfFate.class})
    @DisplayName("Returning Banishing Light is a new source for its enters trigger")
    void blinkedSourceDoesNotExileOriginalTarget() {
        UUID bearsId = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
        UUID opposingLightId = harness.addToBattlefieldAndReturn(player2, new BanishingLight()).getId();
        setUpCast();
        harness.castEnchantment(player1, 0, bearsId);
        harness.passBothPriorities();

        UUID originalLightId = harness.getPermanentId(player1, "Banishing Light");
        harness.setHand(player1, List.of(new FlickerOfFate()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, originalLightId);
        harness.handlePermanentChosen(player1, opposingLightId);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(harness.getPermanentId(player1, "Banishing Light")).isNotEqualTo(originalLightId);
        harness.assertNotOnBattlefield(player2, "Banishing Light");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Can enter when no opponent controls a nonland permanent")
    void entersWithoutLegalTargets() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        setUpCast();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Banishing Light");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The enters trigger does nothing if its target left the battlefield first")
    void targetLeavesBeforeTriggerResolves() {
        UUID opposingLightId = harness.addToBattlefieldAndReturn(player2, new BanishingLight()).getId();
        setUpCast();
        harness.castEnchantment(player1, 0, opposingLightId);
        harness.passBothPriorities();

        naturalize(opposingLightId);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Banishing Light");
        harness.assertInGraveyard(player2, "Banishing Light");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed({DragonFodder.class})
    @DisplayName("An exiled token ceases to exist and does not return")
    void exiledTokenDoesNotReturn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new DragonFodder()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castSorcery(player2, 0);
        harness.passBothPriorities();
        UUID goblinId = findPermanents(player2, "Goblin").getFirst().getId();

        castAndResolve(goblinId);
        assertThat(findPermanents(player2, "Goblin")).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();

        naturalize(harness.getPermanentId(player1, "Banishing Light"));

        assertThat(findPermanents(player2, "Goblin")).hasSize(1);
    }

    @Test
    @CardUsed({Pacifism.class})
    @DisplayName("An Aura attached to the exiled creature goes to its owner's graveyard and stays there")
    void auraOnExiledCreatureGoesToGraveyard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new Pacifism());
        aura.setAttachedTo(bears.getId());
        castAndResolve(bears.getId());

        harness.assertInGraveyard(player1, "Pacifism");

        naturalize(harness.getPermanentId(player1, "Banishing Light"));

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Pacifism");
    }

    @Test
    @CardUsed({Pacifism.class})
    @DisplayName("The owner of an exiled Aura chooses what it enchants as it returns")
    void returningAuraOwnerChoosesHost() {
        Permanent originalHost = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent newHost = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        aura.setAttachedTo(originalHost.getId());
        castAndResolve(aura.getId());
        harness.assertNotOnBattlefield(player2, "Pacifism");

        naturalize(harness.getPermanentId(player1, "Banishing Light"));
        harness.handlePermanentChosen(player2, newHost.getId());

        assertThat(findPermanent(player2, "Pacifism").getAttachedTo()).isEqualTo(newHost.getId());
    }

    @Test
    @CardUsed({AjaniCallerOfThePride.class})
    @DisplayName("An exiled planeswalker returns as a new permanent with its printed loyalty")
    void planeswalkerReturnsWithPrintedLoyalty() {
        Permanent ajani = harness.addToBattlefieldAndReturn(player2, new AjaniCallerOfThePride());
        ajani.setCounterCount(CounterType.LOYALTY, 1);
        castAndResolve(ajani.getId());
        harness.assertNotOnBattlefield(player2, "Ajani, Caller of the Pride");

        naturalize(harness.getPermanentId(player1, "Banishing Light"));

        Permanent returned = findPermanent(player2, "Ajani, Caller of the Pride");
        assertThat(returned.getId()).isNotEqualTo(ajani.getId());
        assertThat(returned.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @CardUsed({HistoryOfBenalia.class})
    @DisplayName("An exiled Saga returns with one lore counter and triggers its first chapter (CR 715.3a)")
    void sagaReturnsWithLoreCounterAndTriggersFirstChapter() {
        Permanent saga = harness.addToBattlefieldAndReturn(player2, new HistoryOfBenalia());
        saga.setCounterCount(CounterType.LORE, 2);
        castAndResolve(saga.getId());
        harness.assertNotOnBattlefield(player2, "History of Benalia");

        naturalize(harness.getPermanentId(player1, "Banishing Light"));

        assertThat(findPermanent(player2, "History of Benalia").getCounterCount(CounterType.LORE)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(findPermanents(player2, "Knight")).hasSize(1);
    }

    private void naturalize(UUID targetId) {
        harness.setHand(player1, List.of(new Naturalize()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveInstant(player1, 0, targetId);
    }
}
