package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.h.Helvault;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AfflictedDeserter.class, Ornithopter.class, DarksteelRelic.class,
        Helvault.class, LeylineOfTheVoid.class})
class AfflictedDeserterTest extends BaseCardTest {

    @Test
    @DisplayName("Transforms at upkeep when no spells were cast last turn")
    void transformsWhenNoSpellsCastLastTurn() {
        harness.addToBattlefield(player1, new AfflictedDeserter());
        Permanent deserter = findPermanent(player1, "Afflicted Deserter");
        LastTurnFixtures.noSpellsCast(gd);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(deserter.isTransformed()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Doesn't transform when a spell was cast last turn")
    void doesNotTransformWhenSpellCastLastTurn() {
        harness.addToBattlefield(player1, new AfflictedDeserter());
        Permanent deserter = findPermanent(player1, "Afflicted Deserter");
        LastTurnFixtures.spellsCast(gd, player1.getId(), 1);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(deserter.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Transforming into Werewolf Ransacker may destroy an artifact and deal 3 damage to its controller")
    void transformTriggerDestroysArtifactAndDealsDamage() {
        harness.addToBattlefield(player2, new Ornithopter());
        Permanent artifact = findPermanent(player2, "Ornithopter");
        int lifeBefore = gd.getLife(player2.getId());

        transformAndChooseArtifact(artifact);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player2, "Ornithopter");
        harness.assertInGraveyard(player2, "Ornithopter");
        harness.assertLife(player2, lifeBefore - 3);
        assertThat(findPermanent(player1, "Werewolf Ransacker").isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Declining to destroy the artifact deals no damage")
    void transformTriggerCanBeDeclined() {
        harness.addToBattlefield(player2, new Ornithopter());
        Permanent artifact = findPermanent(player2, "Ornithopter");
        int lifeBefore = gd.getLife(player2.getId());

        transformAndChooseArtifact(artifact);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Ornithopter");
        harness.assertLife(player2, lifeBefore);
        assertThat(findPermanent(player1, "Werewolf Ransacker").isTransformed()).isTrue();
    }

    @Test
    @DisplayName("No damage is dealt when the artifact is indestructible")
    void noDamageWhenIndestructibleArtifact() {
        harness.addToBattlefield(player2, new DarksteelRelic());
        Permanent relic = findPermanent(player2, "Darksteel Relic");
        int lifeBefore = gd.getLife(player2.getId());

        transformAndChooseArtifact(relic);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player2, "Darksteel Relic");
        harness.assertLife(player2, lifeBefore);
    }

    @Test
    @DisplayName("Werewolf Ransacker transforms back when a player cast two spells last turn")
    void werewolfTransformsBackWhenTwoSpellsCast() {
        harness.addToBattlefield(player1, new AfflictedDeserter());
        Permanent deserter = findPermanent(player1, "Afflicted Deserter");
        LastTurnFixtures.noSpellsCast(gd);
        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(deserter.isTransformed()).isTrue();

        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);
        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(deserter.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Werewolf Ransacker doesn't transform back when two players cast one spell each last turn")
    void werewolfDoesNotTransformWhenOneSpellCast() {
        harness.addToBattlefield(player1, new AfflictedDeserter());
        Permanent deserter = findPermanent(player1, "Afflicted Deserter");
        LastTurnFixtures.noSpellsCast(gd);
        advanceToUpkeep(player1);
        resolveAllTriggers();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(deserter.isTransformed()).isTrue();

        LastTurnFixtures.spellsCast(gd, player1.getId(), 1);
        LastTurnFixtures.spellsCast(gd, player2.getId(), 1);
        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(deserter.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Transforms in an opponent's upkeep and leaves nothing pending without an artifact to target")
    void transformTriggerNoArtifacts() {
        harness.addToBattlefield(player1, new AfflictedDeserter());
        Permanent deserter = findPermanent(player1, "Afflicted Deserter");
        LastTurnFixtures.noSpellsCast(gd);

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(deserter.isTransformed()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Destroying your own artifact deals 3 damage to you")
    void canDestroyOwnArtifactAndDamageItsController() {
        harness.addToBattlefield(player1, new Helvault());
        Permanent artifact = findPermanent(player1, "Helvault");
        int lifeBefore = gd.getLife(player1.getId());

        transformAndChooseArtifact(artifact);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Helvault");
        harness.assertNotOnBattlefield(player1, "Helvault");
        harness.assertLife(player1, lifeBefore - 3);
    }

    @Test
    @DisplayName("No damage is dealt when the destroyed artifact is exiled instead of put into a graveyard")
    void noDamageWhenArtifactIsExiledInsteadOfEnteringGraveyard() {
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        harness.addToBattlefield(player2, new Ornithopter());
        Permanent artifact = findPermanent(player2, "Ornithopter");
        int lifeBefore = gd.getLife(player2.getId());

        transformAndChooseArtifact(artifact);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player2, "Ornithopter");
        harness.assertNotInGraveyard(player2, "Ornithopter");
        assertThat(gd.exiledCards).anySatisfy(entry -> {
            assertThat(entry.card()).isSameAs(artifact.getCard());
            assertThat(entry.ownerId()).isEqualTo(player2.getId());
        });
        harness.assertLife(player2, lifeBefore);
    }

    @Test
    @DisplayName("A destroyed artifact token is put into a graveyard, so its controller is dealt 3 damage")
    void destroyedArtifactTokenDamagesItsController() {
        Ornithopter tokenCard = new Ornithopter();
        tokenCard.setToken(true);
        Permanent token = harness.addToBattlefieldAndReturn(player2, tokenCard);
        int lifeBefore = gd.getLife(player2.getId());

        transformAndChooseArtifact(token);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player2, "Ornithopter");
        harness.assertLife(player2, lifeBefore - 3);
    }

    @Test
    @DisplayName("The damage is dealt to the destroyed artifact's controller, not its owner")
    void damagesControllerRatherThanOwner() {
        Ornithopter card = new Ornithopter();
        card.setOwnerId(player1.getId());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, card);
        setOwnerAndController(artifact, player1, player2);
        int ownerLifeBefore = gd.getLife(player1.getId());
        int controllerLifeBefore = gd.getLife(player2.getId());

        transformAndChooseArtifact(artifact);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertLife(player1, ownerLifeBefore);
        harness.assertLife(player2, controllerLifeBefore - 3);
    }

    @Test
    @DisplayName("The transform trigger can't target a nonartifact permanent")
    void cannotTargetNonartifactPermanent() {
        harness.addToBattlefield(player2, new Ornithopter());
        Permanent deserter = harness.addToBattlefieldAndReturn(player1, new AfflictedDeserter());
        LastTurnFixtures.noSpellsCast(gd);
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, deserter.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void transformAndChooseArtifact(Permanent artifact) {
        harness.addToBattlefield(player1, new AfflictedDeserter());
        LastTurnFixtures.noSpellsCast(gd);
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        // The target is chosen when the trigger goes on the stack, before its optional effect resolves.
        harness.handlePermanentChosen(player1, artifact.getId());
        harness.assertOnBattlefield(player1, "Werewolf Ransacker");
        resolveAllTriggers();
    }
}
