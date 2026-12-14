package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LockeTreasureHunter.class, Forest.class, GrizzlyBears.class, HillGiant.class, Shock.class,
        LeylineOfTheVoid.class})
class LockeTreasureHunterTest extends BaseCardTest {

    @Test
    @DisplayName("Locke can't be blocked by a creature with greater power")
    void cannotBeBlockedByCreatureWithGreaterPower() {
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        Permanent attacker = addReadyLocke();
        attacker.setAttacking(true);

        assertThatThrownBy(() -> declareBlock(blocker, attacker))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Locke can be blocked by a creature with equal power")
    void canBeBlockedByCreatureWithEqualPower() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent attacker = addReadyLocke();
        attacker.setAttacking(true);

        declareBlock(blocker, attacker);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Mug mills each player and creates a Treasure for a milled land")
    void mugsEachPlayerAndCreatesTreasureForAnyMilledLand() {
        Forest land = new Forest();
        Shock spell = new Shock();
        harness.setLibrary(player1, List.of(land));
        harness.setLibrary(player2, List.of(spell));
        addReadyLocke();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(land);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(spell);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(gd.graveyardCastFilterPermissions()).hasSize(1);
    }

    @Test
    @DisplayName("Only one milled spell may be cast from a graveyard, for its normal cost")
    void mayCastOneMilledSpellFromAnyPlayersGraveyardForItsNormalCost() {
        GrizzlyBears bears = new GrizzlyBears();
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(bears));
        harness.setLibrary(player2, List.of(shock));
        addReadyLocke();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.ensurePriority(player1);
        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(shock.getId()).targetId(player2.getId()).build());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == shock);
        assertThat(gd.graveyardCastFilterPermissions()).isEmpty();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(bears.getId()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be cast from graveyard");
    }

    @Test
    @DisplayName("Only one Treasure when both players mill lands")
    void createsOnlyOneTreasureWhenBothPlayersMillLands() {
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));
        addReadyLocke();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(findPermanents(player2, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("No Treasure when no land was milled")
    void createsNoTreasureWhenNeitherPlayerMillsALand() {
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new Shock()));
        addReadyLocke();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("A milled land exiled instead of going to a graveyard still makes a Treasure")
    void createsTreasureWhenMilledLandIsExiledInsteadOfEnteringGraveyard() {
        Forest land = new Forest();
        harness.setLibrary(player1, List.of(new Shock()));
        harness.setLibrary(player2, List.of(land));
        addReadyLocke();
        harness.addToBattlefield(player1, new LeylineOfTheVoid());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(land.getId())).isNotNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(land);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
    }

    @Test
    @DisplayName("A milled spell exiled instead of going to a graveyard may be cast from exile")
    void mayCastMilledSpellFromExileWhenGraveyardEntryIsReplaced() {
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(shock));
        addReadyLocke();
        harness.addToBattlefield(player1, new LeylineOfTheVoid());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, shock.getId(), player2.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == shock);
    }

    @Test
    @DisplayName("A milled creature follows normal timing: not in combat, but in a main phase")
    void cannotCastCreatureDuringCombatButCanCastItInMainPhase() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.setLibrary(player2, List.of(new Shock()));
        addReadyLocke();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.castFromGraveyard(player1, bears.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == bears);
    }

    @Test
    @DisplayName("A card already in a graveyard before the mill can't be cast")
    void cannotCastAnUnrelatedCardAlreadyInGraveyard() {
        Shock unrelated = new Shock();
        harness.setGraveyard(player1, List.of(unrelated));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Shock()));
        addReadyLocke();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(unrelated.getId())
                .targetId(player2.getId()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be cast from graveyard");
    }

    private Permanent addReadyLocke() {
        return addCreatureReady(player1, new LockeTreasureHunter());
    }

    private void declareBlock(Permanent blocker, Permanent attacker) {
        prepareDeclareBlockers();

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));
    }

    @Test
    @DisplayName("After a spell is cast from the milled card in a graveyard, the one in exile can't be cast too")
    void graveyardCastUsesUpTheExiledCardsPermission() {
        Shock own = new Shock();
        Shock exiled = new Shock();
        harness.setLibrary(player1, List.of(own));
        harness.setLibrary(player2, List.of(exiled));
        addReadyLocke();
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 2);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(own.getId()).targetId(player2.getId()).build());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromExile(player1, exiled.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("After a spell is cast from the milled card in exile, the one in a graveyard can't be cast too")
    void exileCastUsesUpTheGraveyardCardsPermission() {
        Shock own = new Shock();
        Shock exiled = new Shock();
        harness.setLibrary(player1, List.of(own));
        harness.setLibrary(player2, List.of(exiled));
        addReadyLocke();
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castFromExile(player1, exiled.getId(), player2.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(own.getId())
                .targetId(player2.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
    }
}
