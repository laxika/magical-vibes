package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DismantlingBlow;
import com.github.laxika.magicalvibes.cards.d.DrakeSkullCameo;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.k.KavuLair;
import com.github.laxika.magicalvibes.cards.r.RagingKavu;
import com.github.laxika.magicalvibes.cards.y.YavimayaBarbarian;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuraShards.class, DismantlingBlow.class, DrakeSkullCameo.class, Forest.class, KavuLair.class,
        RagingKavu.class, YavimayaBarbarian.class})
class AuraShardsTest extends BaseCardTest {

    @Test
    @DisplayName("A creature entering under your control may destroy a target artifact")
    void creatureEnteringMayDestroyArtifact() {
        harness.addToBattlefield(player1, new AuraShards());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new DrakeSkullCameo());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();

        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Drake-Skull Cameo");
    }

    @Test
    @DisplayName("A creature entering under your control may destroy a target enchantment")
    void creatureEnteringMayDestroyEnchantment() {
        harness.addToBattlefield(player1, new AuraShards());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new KavuLair());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();

        harness.handlePermanentChosen(player1, enchantment.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Kavu Lair");
    }

    @Test
    @DisplayName("Declining the trigger does not destroy the target")
    void declineDoesNotDestroyTarget() {
        harness.addToBattlefield(player1, new AuraShards());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new DrakeSkullCameo());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();

        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Drake-Skull Cameo");
    }

    @Test
    @DisplayName("A creature entering under an opponent's control does not trigger Aura Shards")
    void opponentCreatureDoesNotTrigger() {
        harness.addToBattlefield(player1, new AuraShards());

        castRagingKavu(player2);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Aura Shards itself is a legal target when no other artifact or enchantment is present")
    void auraShardsCanTargetItself() {
        Permanent shards = harness.addToBattlefieldAndReturn(player1, new AuraShards());
        harness.addToBattlefield(player2, new Forest());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();

        assertThat(gd.interaction.activeInteraction(com.github.laxika.magicalvibes.model.PendingInteraction.PermanentChoice.class)
                .validIds()).containsExactly(shards.getId());
        harness.assertOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("A creature entering may destroy an artifact its controller controls")
    void creatureEnteringMayDestroyOwnArtifact() {
        harness.addToBattlefield(player1, new AuraShards());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new DrakeSkullCameo());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();

        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Drake-Skull Cameo");
    }

    @Test
    @DisplayName("Aura Shards may destroy itself when its trigger resolves")
    void mayDestroyItself() {
        Permanent shards = harness.addToBattlefieldAndReturn(player1, new AuraShards());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();
        harness.handlePermanentChosen(player1, shards.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Aura Shards");
        harness.assertNotOnBattlefield(player1, "Aura Shards");
        harness.assertOnBattlefield(player1, "Yavimaya Barbarian");
    }

    @Test
    @DisplayName("The controller may spare Aura Shards when it is the only legal target")
    void mayDeclineToDestroyItself() {
        Permanent shards = harness.addToBattlefieldAndReturn(player1, new AuraShards());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();
        harness.handlePermanentChosen(player1, shards.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "Aura Shards");
        harness.assertNotInGraveyard(player1, "Aura Shards");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A noncreature artifact entering does not trigger Aura Shards")
    void noncreatureEnteringDoesNotTrigger() {
        harness.addToBattlefield(player1, new AuraShards());

        harness.castFromHand(player1, new DrakeSkullCameo(), "{3}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Drake-Skull Cameo");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The trigger still destroys its target after Aura Shards has left the battlefield")
    void triggerResolvesAfterSourceLeaves() {
        Permanent shards = harness.addToBattlefieldAndReturn(player1, new AuraShards());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new DrakeSkullCameo());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();
        harness.handlePermanentChosen(player1, artifact.getId());
        castDismantlingBlow(player1, shards);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Aura Shards");

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Drake-Skull Cameo");
    }

    @Test
    @DisplayName("The trigger doesn't resolve or offer a choice when its target has left the battlefield")
    void triggerDoesNotResolveWithoutItsTarget() {
        harness.addToBattlefield(player1, new AuraShards());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new DrakeSkullCameo());

        castYavimayaBarbarian(player1);
        resolveCreatureAndTrigger();
        harness.handlePermanentChosen(player1, artifact.getId());
        castDismantlingBlow(player1, artifact);
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Drake-Skull Cameo");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Aura Shards");
    }

    private void castDismantlingBlow(Player player, Permanent target) {
        harness.setHand(player, List.of(new DismantlingBlow()));
        harness.addMana(player, ManaColor.WHITE, 3);
        harness.castInstant(player, 0, target.getId());
    }

    private void castYavimayaBarbarian(Player player) {
        harness.castFromHand(player, new YavimayaBarbarian(), "{R}{G}");
    }

    private void castRagingKavu(Player player) {
        harness.castFromHand(player, new RagingKavu(), "{1}{R}{G}");
    }

    private void resolveCreatureAndTrigger() {
        harness.passBothPriorities();
    }
}
