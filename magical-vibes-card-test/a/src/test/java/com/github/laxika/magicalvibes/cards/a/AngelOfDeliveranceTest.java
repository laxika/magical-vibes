package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.r.RabidBite;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelOfDeliverance.class, Forest.class, GrizzlyBears.class, Naturalize.class, Pacifism.class,
        RabidBite.class})
class AngelOfDeliveranceTest extends BaseCardTest {

    @Test
    @DisplayName("Delirium exiles a target creature an opponent controls when this deals damage")
    void deliriumExilesOpponentCreature() {
        setDelirium();
        addAttacker();
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("The ability does not trigger without delirium")
    void doesNotTriggerWithoutDelirium() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Forest(), new Naturalize()));
        addAttacker();
        addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("The ability cannot target a creature its controller controls")
    void cannotTargetOwnCreature() {
        setDelirium();
        addAttacker();
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, opponentCreature.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The condition is checked again when the ability resolves")
    void checksDeliriumOnResolution() {
        setDelirium();
        addAttacker();
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.handlePermanentChosen(player1, target.getId());
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Four cards with only three card types among them don't enable delirium")
    void fourCardsWithOnlyThreeTypesDoNotEnableDelirium() {
        harness.setGraveyard(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new Forest(), new Naturalize()));
        addAttacker();
        addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Card types in an opponent's graveyard don't enable delirium")
    void opponentGraveyardDoesNotEnableDelirium() {
        harness.setGraveyard(player2, List.of(
                new GrizzlyBears(), new Forest(), new Naturalize(), new Pacifism()));
        addAttacker();
        addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Combat damage dealt to a blocking creature triggers the ability")
    void damageToCreatureAlsoTriggersExile() {
        setDelirium();
        addAttacker();
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getId().equals(target.getCard().getId()));
    }

    @Test
    @DisplayName("Dealing damage to two blockers at once triggers the ability only once")
    void damageToTwoBlockersTriggersOnce() {
        setDelirium();
        addAttacker();
        Permanent firstBlocker = addBlocker(0);
        Permanent secondBlocker = addBlocker(0);
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent spared = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0,
                Map.of(firstBlocker.getId(), 3, secondBlocker.getId(), 3));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(spared);
        assertThat(gd.getPlayerExiledCards(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The ability triggers even if Angel of Deliverance dies in the same combat damage")
    void triggersWhenAngelDiesSimultaneously() {
        setDelirium();
        Permanent angel = addAttacker();
        angel.setMarkedDamage(4);
        addBlocker(0);
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.assertInGraveyard(player1, "Angel of Deliverance");
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getId().equals(target.getCard().getId()));
    }

    @Test
    @DisplayName("A creature you control dying in the same combat damage doesn't enable delirium in time")
    void creatureDyingSimultaneouslyDoesNotEnableDelirium() {
        harness.setGraveyard(player1, List.of(new Forest(), new Naturalize(), new Pacifism()));
        addAttacker();
        Permanent ownBears = addCreatureReady(player1, new GrizzlyBears());
        ownBears.setAttacking(true);
        addBlocker(1);
        Permanent bystander = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertLife(player2, 14);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(bystander);
    }

    @Test
    @DisplayName("A creature dealt lethal damage by the Angel can't be targeted by the ability")
    void creatureKilledByTheDamageIsNotALegalTarget() {
        setDelirium();
        addAttacker();
        addBlocker(0);

        resolveCombat();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Noncombat damage dealt by the Angel triggers the ability")
    void noncombatDamageTriggersExile() {
        setDelirium();
        Permanent angel = addCreatureReady(player1, new AngelOfDeliverance());
        Permanent bitten = addCreatureReady(player2, new GrizzlyBears());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        castRabidBite(angel, bitten);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getId().equals(target.getCard().getId()));
    }

    @Test
    @DisplayName("The sorcery that makes the Angel deal damage isn't in the graveyard yet for delirium")
    void resolvingSorceryDoesNotCountForDelirium() {
        harness.setGraveyard(player1, List.of(new Forest(), new Naturalize(), new Pacifism()));
        Permanent angel = addCreatureReady(player1, new AngelOfDeliverance());
        Permanent bitten = addCreatureReady(player2, new GrizzlyBears());
        Permanent bystander = addCreatureReady(player2, new GrizzlyBears());

        castRabidBite(angel, bitten);

        harness.assertInGraveyard(player1, "Rabid Bite");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(bystander);
    }

    private void castRabidBite(Permanent source, Permanent victim) {
        harness.setHand(player1, List.of(new RabidBite()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castSorcery(player1, 0, List.of(source.getId(), victim.getId()));
        harness.passBothPriorities();
    }

    private Permanent addBlocker(int attackerIndex) {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(attackerIndex);
        return blocker;
    }

    private void setDelirium() {
        harness.setGraveyard(player1, List.of(
                new GrizzlyBears(), new Forest(), new Naturalize(), new Pacifism()));
    }

    private Permanent addAttacker() {
        Permanent angel = addCreatureReady(player1, new AngelOfDeliverance());
        angel.setAttacking(true);
        return angel;
    }
}
