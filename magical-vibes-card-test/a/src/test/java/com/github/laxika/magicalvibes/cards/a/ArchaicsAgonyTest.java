package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JudithCarnageConnoisseur;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SoulScarMage;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.cards.w.WandOfTheWorldsoul;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchaicsAgony.class, GrizzlyBears.class, JudithCarnageConnoisseur.class, Mountain.class, RagingGoblin.class,
        Shock.class, SoulScarMage.class, Twincast.class, WandOfTheWorldsoul.class})
class ArchaicsAgonyTest extends BaseCardTest {

    @Test
    @DisplayName("Converge X equals number of colors spent to cast")
    void convergeXEqualsColorsSpent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0, target.getId());

        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getXValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("Colorless mana alone gives converge X of 1 when only one colored mana is spent")
    void singleColorGivesConvergeOne() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castSorcery(player1, 0, target.getId());

        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deals converge damage to target creature")
    void dealsConvergeDamage() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Exiles top cards equal to excess damage and grants play permission")
    void exilesTopCardsForExcessDamage() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        Card topCard = new Shock();
        gd.playerDecks.get(player1.getId()).add(0, topCard);

        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(topCard.getId()));
        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
        assertThat(ExilePlayPermissions.durationPlayers(gd, Duration.UNTIL_END_OF_YOUR_NEXT_TURN))
                .containsEntry(topCard.getId(), player1.getId());
    }

    @Test
    @DisplayName("No excess damage means no library cards exiled")
    void noExcessDamageExilesNothing() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        Card topCard = new Shock();
        gd.playerDecks.get(player1.getId()).add(0, topCard);
        int librarySizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySizeBefore);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(topCard.getId());
    }

    @Test
    @DisplayName("Exile play permission expires at end of controller's next turn")
    void playPermissionExpiresAtCorrectTurn() {
        harness.setHand(player2, List.of());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());

        Card topCard = new Shock();
        gd.playerDecks.get(player1.getId()).add(0, topCard);

        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, target.getId());
        UUID exiledId = topCard.getId();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(exiledId);
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(exiledId);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(exiledId);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(topCard);
    }

    @Test
    @DisplayName("Rejects illegal non-creature target")
    void rejectsNonCreatureTarget() {
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Five colors exile exactly three cards beyond a two-toughness creature")
    void fiveColorsExileExactlyThreeTopCards() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card first = new Shock();
        Card second = new RagingGoblin();
        Card third = new GrizzlyBears();
        Card fourth = new Shock();
        harness.setLibrary(player1, List.of(first, second, third, fourth));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        for (ManaColor color : List.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK,
                ManaColor.RED, ManaColor.GREEN)) {
            harness.addMana(player1, color, 1);
        }

        harness.castAndResolveSorcery(player1, 0, target.getId());

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(first, second, third);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(fourth);
        for (Card card : List.of(first, second, third)) {
            assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
        }
    }

    @Test
    @DisplayName("Already marked damage reduces the damage needed before excess")
    void markedDamageCountsTowardLethalDamage() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setMarkedDamage(1);
        Card topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("Excess damage cannot exile more cards than the library contains")
    void excessDamageWithShortLibrary() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Card topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("An illegal target at resolution prevents the library exile")
    void missingTargetPreventsExile() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new ArchaicsAgony(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0, target.getId());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An exiled spell may be cast by paying its normal cost")
    void canCastExiledCard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, target.getId());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromExile(player1, topCard.getId(), player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Shock");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(topCard);
    }

    @Test
    @CardUsed({ArchaicsAgony.class, GrizzlyBears.class, Shock.class, SoulScarMage.class})
    @DisplayName("Damage replaced by Soul-Scar Mage does not cause excess-damage exile")
    void replacedDamageExilesNothing() {
        harness.addToBattlefield(player1, new SoulScarMage());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.withAutoStop(gd.currentStep, () -> {
            harness.castSorcery(player1, 0, target.getId());
            resolveAllTriggers();
        });

        assertThat(gd.stack).isEmpty();
        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(3);
        assertThat(target.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(topCard.getId());
    }

    @Test
    @CardUsed({ArchaicsAgony.class, GrizzlyBears.class, Shock.class, WandOfTheWorldsoul.class})
    @DisplayName("A creature tapped for convoke doesn't add its color to the colors of mana spent")
    void convokeCreatureIsNotManaSpent() {
        Permanent convoker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent wand = harness.addToBattlefieldAndReturn(player1, new WandOfTheWorldsoul());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(wand), 1, null, null);
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new Shock()));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castInstantWithConvoke(player1, 0, List.of(target.getId()), List.of(convoker.getId()));
        harness.passBothPriorities();

        assertThat(convoker.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Archaic's Agony");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(target.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @CardUsed({ArchaicsAgony.class, GrizzlyBears.class, JudithCarnageConnoisseur.class, Shock.class})
    @DisplayName("With deathtouch, all damage beyond the first is excess damage")
    void deathtouchMakesDamageBeyondOneExcess() {
        harness.addToBattlefield(player1, new JudithCarnageConnoisseur());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card first = new Shock();
        Card second = new Shock();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castSorcery(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "That spell gains deathtouch and lifelink");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player1, 22);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(first);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second);
    }

    @Test
    @CardUsed({ArchaicsAgony.class, GrizzlyBears.class, Mountain.class})
    @DisplayName("An exiled land may be played")
    void canPlayExiledLand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card land = new Mountain();
        harness.setLibrary(player1, List.of(land));
        harness.setHand(player1, List.of(new ArchaicsAgony()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.castFromExile(player1, land.getId());

        harness.assertOnBattlefield(player1, "Mountain");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({ArchaicsAgony.class, GrizzlyBears.class, Shock.class, Twincast.class})
    @DisplayName("A spell copy has no colors spent and deals zero damage")
    void spellCopyDoesNotCopyConvergeValue() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard));
        ArchaicsAgony agony = new ArchaicsAgony();
        harness.setHand(player1, List.of(agony, new Twincast()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castSorcery(player1, 0, target.getId());
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, agony.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);

        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(target.getMarkedDamage()).isEqualTo(1);
    }
}
