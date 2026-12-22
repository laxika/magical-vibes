package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeylineOfSanctity;
import com.github.laxika.magicalvibes.cards.o.Oraxid;
import com.github.laxika.magicalvibes.cards.r.RathsEdge;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherBarrier.class, Oraxid.class, RathsEdge.class, LeylineOfSanctity.class})
class AetherBarrierTest extends BaseCardTest {

    @Test
    @DisplayName("Aether Barrier triggers for an opponent's creature spell")
    void triggersForOpponentCreatureSpell() {
        harness.addToBattlefield(player1, new AetherBarrier());

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Oraxid(), "{3}{U}");

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Aether Barrier also triggers when its controller casts a creature spell")
    void triggersWhenControllerCastsCreatureSpell() {
        harness.addToBattlefield(player1, new AetherBarrier());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.forceActivePlayer(player1);
        harness.castFromHand(player1, new Oraxid(), "{3}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Aether Barrier does not trigger for a noncreature spell")
    void doesNotTriggerForNoncreatureSpell() {
        harness.addToBattlefield(player1, new AetherBarrier());

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new AetherBarrier(), "{2}{U}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The caster may pay {1} instead of sacrificing a permanent")
    void casterPaysInsteadOfSacrificing() {
        harness.addToBattlefield(player1, new AetherBarrier());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.forceActivePlayer(player2);
        harness.addToBattlefield(player2, new Oraxid());
        harness.castFromHand(player2, new Oraxid(), "{3}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleMayAbilityChosen(player2, true);

        harness.assertOnBattlefield(player2, "Oraxid");
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("The controller can sacrifice Aether Barrier before their creature resolves")
    void controllerCanSacrificeBarrierItself() {
        harness.addToBattlefield(player1, new AetherBarrier());
        harness.addToBattlefield(player1, new Oraxid());
        var barrierId = harness.getPermanentId(player1, "Aether Barrier");

        harness.forceActivePlayer(player1);
        harness.castFromHand(player1, new Oraxid(), "{3}{U}");
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(barrierId).hasSize(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(barrierId));

        harness.assertInGraveyard(player1, "Aether Barrier");
        harness.assertNotOnBattlefield(player1, "Aether Barrier");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A caster with no permanents who can't pay sacrifices nothing and the creature still resolves")
    void noPermanentsDoesNotPreventCreatureResolving() {
        harness.addToBattlefield(player1, new AetherBarrier());
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Oraxid(), "{3}{U}");
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Aether Barrier");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Oraxid");
        harness.assertNotInGraveyard(player2, "Oraxid");
    }

    @Test
    @DisplayName("A caster who declines to pay keeps their mana and chooses any permanent, a land included")
    void casterWithManaDeclinesAndSacrificesLand() {
        harness.addToBattlefield(player1, new AetherBarrier());
        harness.addToBattlefield(player2, new Oraxid());
        var landId = harness.addToBattlefieldAndReturn(player2, new RathsEdge()).getId();

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Oraxid(), "{3}{U}");
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validIds()).contains(landId).hasSize(2);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        harness.handleMultiplePermanentsChosen(player2, List.of(landId));

        harness.assertInGraveyard(player2, "Rath's Edge");
        harness.assertOnBattlefield(player2, "Oraxid");
        harness.assertOnBattlefield(player1, "Aether Barrier");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The caster may tap a land for mana to pay while the ability resolves")
    void casterProducesManaDuringPayment() {
        harness.addToBattlefield(player1, new AetherBarrier());
        var land = harness.addToBattlefieldAndReturn(player2, new RathsEdge());

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Oraxid(), "{3}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.tapPermanent(player2, 0);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(land.isTapped()).isTrue();
        harness.assertOnBattlefield(player2, "Rath's Edge");
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("The caster isn't targeted: a caster with hexproof still sacrifices a permanent")
    void casterWithHexproofStillSacrifices() {
        harness.addToBattlefield(player1, new AetherBarrier());
        harness.addToBattlefield(player2, new LeylineOfSanctity());

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Oraxid(), "{3}{U}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Leyline of Sanctity");
        harness.assertNotOnBattlefield(player2, "Leyline of Sanctity");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A caster who can't pay sacrifices a permanent of their choice")
    void casterSacrificesWhenTheyCannotPay() {
        harness.addToBattlefield(player1, new AetherBarrier());
        harness.addToBattlefield(player2, new Oraxid());
        harness.addToBattlefield(player2, new Oraxid());

        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Oraxid(), "{3}{U}");
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validIds()).hasSize(2);

        harness.handleMultiplePermanentsChosen(player2, List.of(choice.validIds().getFirst()));

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(1);
        harness.assertInGraveyard(player2, "Oraxid");
    }
}
