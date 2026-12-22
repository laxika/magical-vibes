package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvenCloudchaser.class, GloriousAnthem.class, AngelicChorus.class, GrizzlyBears.class, Pacifism.class})
class AvenCloudchaserTest extends BaseCardTest {

    @Test
    @DisplayName("ETB destroys only the chosen Aura, leaving the enchanted creature and other enchantments")
    void destroysOnlyChosenAura() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        aura.setAttachedTo(creature.getId());
        harness.addToBattlefield(player2, new GloriousAnthem());
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, aura.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Pacifism");
        harness.assertInGraveyard(player2, "Pacifism");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("ETB can target an indestructible enchantment but does not destroy it")
    void doesNotDestroyIndestructibleEnchantment() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        PermanentGrants.keywordUntilEndOfTurn(gd, target, Keyword.INDESTRUCTIBLE);
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Glorious Anthem");
        harness.assertNotInGraveyard(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("Entering without being cast still destroys an enchantment")
    void enteringWithoutCastingTriggersDestruction() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        harness.enterBattlefieldAndReturn(player1, new AvenCloudchaser());

        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Aven Cloudchaser");
        harness.assertNotOnBattlefield(player2, "Glorious Anthem");
        harness.assertInGraveyard(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("ETB destroys its target even after Aven Cloudchaser leaves")
    void triggerResolvesAfterSourceLeaves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());

        Permanent source = findPermanent(player1, "Aven Cloudchaser");
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, source));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Aven Cloudchaser");
        harness.assertNotOnBattlefield(player2, "Glorious Anthem");
        harness.assertInGraveyard(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("Casting Aven Cloudchaser does not choose its ETB target")
    void castingDoesNotChooseEtbTarget() {
        harness.addToBattlefield(player2, new GloriousAnthem());
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Aven Cloudchaser");
        assertThat(entry.getTargetId()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Resolving Aven Cloudchaser enters battlefield and triggers ETB destroy")
    void resolvingEntersBattlefieldAndTriggersEtb() {
        harness.addToBattlefield(player2, new GloriousAnthem());
        UUID targetId = harness.getPermanentId(player2, "Glorious Anthem");
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        // Resolve creature spell → enters battlefield, ETB triggers
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aven Cloudchaser");
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, targetId);

        // ETB triggered ability should be on stack
        assertThat(gd.stack).hasSize(1);
        StackEntry trigger = gd.stack.getFirst();
        assertThat(trigger.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(trigger.getCard().getName()).isEqualTo("Aven Cloudchaser");
        assertThat(trigger.getTargetId()).isEqualTo(targetId);

        harness.passBothPriorities();
    }

    @Test
    @DisplayName("ETB resolves and destroys target enchantment")
    void etbDestroysTargetEnchantment() {
        harness.addToBattlefield(player2, new GloriousAnthem());
        UUID targetId = harness.getPermanentId(player2, "Glorious Anthem");
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player2, "Glorious Anthem");
        harness.assertInGraveyard(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("Cannot target a creature with Aven Cloudchaser's ETB")
    void cannotTargetCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        harness.passBothPriorities();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        harness.handlePermanentChosen(player1, enchantment.getId());
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Chooses an enchantment that enters before the ETB is put on the stack")
    void choosesTargetWhenEtbIsPutOnStack() {
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");
        harness.addToBattlefield(player2, new GloriousAnthem());
        UUID targetId = harness.getPermanentId(player2, "Glorious Anthem");

        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Glorious Anthem");
        harness.assertInGraveyard(player2, "Glorious Anthem");
    }

    @Test
    @DisplayName("Can destroy own enchantment with ETB")
    void canDestroyOwnEnchantment() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GloriousAnthem());
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Glorious Anthem");
        harness.assertInGraveyard(player1, "Glorious Anthem");
    }

    @Test
    @DisplayName("ETB fizzles if target enchantment is removed before resolution")
    void etbFizzlesIfTargetRemoved() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        UUID targetId = target.getId();
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        // Resolve creature spell → choose the ETB target
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);

        // Remove target before ETB resolves
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, target));

        // Resolve ETB → fizzles
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("Can choose an enchantment when the ETB trigger is put on the stack")
    void canChooseEnchantmentAtTriggerTime() {
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID targetId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
        harness.assertInGraveyard(player2, "Angelic Chorus");
    }

    @Test
    @DisplayName("Can cast without a target when no enchantments on battlefield")
    void canCastWithoutTargetWhenNoEnchantments() {
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Aven Cloudchaser");
    }

    @Test
    @DisplayName("ETB cannot remain on the stack when no legal enchantment target exists")
    void etbHasNoLegalTarget() {
        harness.castFromHand(player1, new AvenCloudchaser(), "{3}{W}");

        // Resolve creature spell
        harness.passBothPriorities();

        // Creature should be on battlefield
        harness.assertOnBattlefield(player1, "Aven Cloudchaser");
        // No triggered ability on stack
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        harness.addToBattlefield(player2, new GloriousAnthem());
        harness.setHand(player1, List.of(new AvenCloudchaser()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

}
