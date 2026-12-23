package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.d.DarkwaterEgg;
import com.github.laxika.magicalvibes.cards.d.DuskImp;
import com.github.laxika.magicalvibes.cards.j.JunkGolem;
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

@CardUsed({BashToBits.class, Cancel.class, DarkwaterEgg.class, DuskImp.class, JunkGolem.class})
class BashToBitsTest extends BaseCardTest {

    @Test
    @DisplayName("Bash to Bits destroys target artifact")
    void destroysArtifact() {
        harness.addToBattlefield(player2, new DarkwaterEgg());
        harness.setHand(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 5);

        UUID targetId = harness.getPermanentId(player2, "Darkwater Egg");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Darkwater Egg");
        harness.assertInGraveyard(player2, "Darkwater Egg");
        harness.assertInGraveyard(player1, "Bash to Bits");
    }

    @Test
    @DisplayName("Bash to Bits cannot target a creature")
    void cannotTargetCreature() {
        harness.addToBattlefield(player2, new DuskImp());
        harness.setHand(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 5);

        UUID targetId = harness.getPermanentId(player2, "Dusk Imp");
        assertThatThrownBy(() -> harness.castInstant(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Bash to Bits can target an artifact creature")
    void canTargetArtifactCreature() {
        harness.enterBattlefieldAndReturn(player2, new JunkGolem());
        harness.setHand(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 5);

        UUID targetId = harness.getPermanentId(player2, "Junk Golem");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Junk Golem");
        harness.assertInGraveyard(player2, "Junk Golem");
    }

    @Test
    @DisplayName("Flashback destroys target artifact and exiles Bash to Bits")
    void flashbackDestroysArtifactAndExilesSpell() {
        harness.addToBattlefield(player2, new DarkwaterEgg());
        harness.setGraveyard(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 6);

        UUID targetId = harness.getPermanentId(player2, "Darkwater Egg");
        harness.castAndResolveFlashback(player1, 0, targetId);

        harness.assertNotOnBattlefield(player2, "Darkwater Egg");
        harness.assertInGraveyard(player2, "Darkwater Egg");
        harness.assertNotInGraveyard(player1, "Bash to Bits");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Bash to Bits"));
    }

    @Test
    @DisplayName("Flashback exiles Bash to Bits when its target is gone")
    void flashbackExilesWhenTargetIsGone() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DarkwaterEgg());
        harness.setGraveyard(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castFlashback(player1, 0, target.getId());
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().tryDestroyPermanent(gd, target));
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Bash to Bits");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Bash to Bits"));
    }

    @Test
    @DisplayName("Bash to Bits cannot be cast with an incomplete flashback cost")
    void flashbackRequiresFullCost() {
        harness.addToBattlefield(player2, new DarkwaterEgg());
        harness.setGraveyard(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 5);

        UUID targetId = harness.getPermanentId(player2, "Darkwater Egg");
        assertThatThrownBy(() -> harness.castFlashback(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Bash to Bits can destroy its controller's artifact")
    void destroysOwnArtifact() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new DarkwaterEgg());
        harness.setHand(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player1, "Darkwater Egg");
        harness.assertInGraveyard(player1, "Darkwater Egg");
        harness.assertInGraveyard(player1, "Bash to Bits");
    }

    @Test
    @DisplayName("Flashback requires two red mana even with six total mana")
    void flashbackRequiresTwoRedMana() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DarkwaterEgg());
        harness.setGraveyard(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Darkwater Egg");
        harness.assertInGraveyard(player1, "Bash to Bits");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({BashToBits.class, DarkwaterEgg.class, Cancel.class})
    @DisplayName("A countered flashback Bash to Bits is exiled and its target survives")
    void counteredFlashbackIsExiled() {
        BashToBits bash = new BashToBits();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DarkwaterEgg());
        harness.setGraveyard(player1, List.of(bash));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castFlashback(player1, 0, target.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, bash.getId());

        harness.assertOnBattlefield(player2, "Darkwater Egg");
        harness.assertNotInGraveyard(player1, "Bash to Bits");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(bash.getId()));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Bash to Bits can be cast from hand and then again with flashback")
    void normalCastThenFlashback() {
        BashToBits bash = new BashToBits();
        Permanent first = harness.addToBattlefieldAndReturn(player2, new DarkwaterEgg());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new DarkwaterEgg());
        harness.setHand(player1, List.of(bash));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castAndResolveInstant(player1, 0, first.getId());

        harness.assertInGraveyard(player1, "Bash to Bits");
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(second);

        harness.addMana(player1, ManaColor.RED, 6);
        harness.castAndResolveFlashback(player1, 0, second.getId());

        harness.assertNotOnBattlefield(player2, "Darkwater Egg");
        harness.assertNotInGraveyard(player1, "Bash to Bits");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(bash.getId()));
    }

    @Test
    @DisplayName("Bash to Bits can be cast with flashback during an opponent's upkeep")
    void flashbackDuringOpponentsUpkeep() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DarkwaterEgg());
        harness.setGraveyard(player1, List.of(new BashToBits()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castAndResolveFlashback(player1, 0, target.getId());

        harness.assertInGraveyard(player2, "Darkwater Egg");
        harness.assertNotInGraveyard(player1, "Bash to Bits");
    }

    @Test
    @DisplayName("Bash to Bits cast with flashback cannot target a creature")
    void flashbackCannotTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DuskImp());
        harness.setGraveyard(player1, List.of(new BashToBits()));
        harness.addMana(player1, ManaColor.RED, 6);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Bash to Bits");
    }
}
