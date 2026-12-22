package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.r.RealityRipple;
import com.github.laxika.magicalvibes.cards.t.Thoughtlace;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AwakenerDruid.class, Forest.class, Thoughtlace.class, DryadArbor.class, Island.class, RealityRipple.class})
class AwakenerDruidTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Awakener Druid puts it on the stack without a target")
    void castingPutsOnStackWithTarget() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        UUID forestId = harness.getPermanentId(player1, "Forest");
        harness.castCreature(player1, 0, 0, forestId);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Awakener Druid");
        // The ETB ability chooses the Forest as it is put on the stack (CR 603.3d).
        assertThat(entry.getTargetId()).isNull();
    }

    @Test
    @DisplayName("ETB trigger appears on stack after creature resolves")
    void etbTriggerAppearsOnStack() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        UUID forestId = harness.getPermanentId(player1, "Forest");
        harness.castCreature(player1, 0, 0, forestId);

        // Resolve creature spell
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        harness.assertOnBattlefield(player1, "Awakener Druid");

        // ETB triggered ability should be on stack
        assertThat(gd.stack).hasSize(1);
        StackEntry trigger = gd.stack.getFirst();
        assertThat(trigger.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(trigger.getTargetId()).isEqualTo(forestId);
    }

    @Test
    @DisplayName("ETB resolves and animates target Forest into 4/5 green Treefolk creature")
    void etbAnimatesForest() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        UUID forestId = harness.getPermanentId(player1, "Forest");
        harness.castCreature(player1, 0, 0, forestId);

        resolveAllTriggers();

        GameData gd = harness.getGameData();
        Permanent forest = findPermanent(player1, "Forest");

        assertThat(gd.animatedByFloatingEffect(forest.getId())).isTrue();
        assertThat(gqs.getEffectivePower(gd, forest)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, forest)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, forest)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, forest)).isEqualTo(5);
        assertThat(gqs.getEffectiveSubtypes(gd, forest)).contains(CardSubtype.TREEFOLK);
        assertThat(PermanentGrants.colorsOf(gd, forest)).contains(CardColor.GREEN);

        // It's still a land
        assertThat(gqs.getEffectiveCardTypes(gd, forest)).contains(CardType.LAND);

        // It's a creature now
        assertThat(gqs.isCreature(gd, forest)).isTrue();

        // The animation lasts for as long as Awakener Druid remains on the battlefield
        assertThat(gd.animatedByFloatingEffect(forestId)).isTrue();
    }

    @Test
    @DisplayName("Forest reverts when Awakener Druid is destroyed")
    void forestRevertsWhenDruidDestroyed() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        UUID forestId = harness.getPermanentId(player1, "Forest");
        harness.castCreature(player1, 0, 0, forestId);

        // Resolve creature spell + ETB
        resolveAllTriggers();

        GameData gd = harness.getGameData();

        // Find the Druid permanent and destroy it
        Permanent druid = findPermanent(player1, "Awakener Druid");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().tryDestroyPermanent(gd, druid));

        // Forest should revert
        Permanent forest = findPermanent(player1, "Forest");

        assertThat(gd.animatedByFloatingEffect(forest.getId())).isFalse();
        assertThat(gqs.getEffectiveSubtypes(gd, forest)).doesNotContain(CardSubtype.TREEFOLK);
        assertThat(PermanentGrants.colorsOf(gd, forest)).isEmpty();
        assertThat(gqs.isCreature(gd, forest)).isFalse();
    }

    @Test
    @DisplayName("Forest reverts when Awakener Druid is bounced")
    void forestRevertsWhenDruidBounced() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        UUID forestId = harness.getPermanentId(player1, "Forest");
        harness.castCreature(player1, 0, 0, forestId);

        // Resolve creature spell + ETB
        resolveAllTriggers();

        GameData gd = harness.getGameData();

        // Bounce the Druid to hand
        Permanent druid = findPermanent(player1, "Awakener Druid");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, druid));

        // Forest should revert
        Permanent forest = findPermanent(player1, "Forest");

        assertThat(gd.animatedByFloatingEffect(forest.getId())).isFalse();
        assertThat(gqs.isCreature(gd, forest)).isFalse();
    }

    @Test
    @DisplayName("ETB fizzles if target Forest is removed before resolution")
    void etbFizzlesIfForestRemoved() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        UUID forestId = harness.getPermanentId(player1, "Forest");
        harness.castCreature(player1, 0, 0, forestId);

        // Resolve creature spell → ETB on stack
        harness.passBothPriorities();

        // Remove the Forest before ETB resolves
        harness.getGameData().playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Forest"));

        // Resolve ETB → fizzles
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.animatedByFloatingEffect(forestId)).isFalse();
    }

    @Test
    @DisplayName("ETB has no effect if Awakener Druid leaves before ETB resolves")
    void etbNoEffectIfDruidLeavesBeforeResolution() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        UUID forestId = harness.getPermanentId(player1, "Forest");
        harness.castCreature(player1, 0, 0, forestId);

        // Resolve creature spell → ETB on stack
        harness.passBothPriorities();

        // Remove the Druid before ETB resolves
        GameData gd = harness.getGameData();
        Permanent druid = findPermanent(player1, "Awakener Druid");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, druid));

        // Resolve ETB → no effect
        harness.passBothPriorities();

        Permanent forest = findPermanent(player1, "Forest");

        assertThat(gd.animatedByFloatingEffect(forest.getId())).isFalse();
        assertThat(gqs.isCreature(gd, forest)).isFalse();
    }

    @Test
    @DisplayName("Can cast without target when no Forests on battlefield")
    void canCastWithoutTarget() {
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Awakener Druid");
    }

    @Test
    @DisplayName("ETB does not trigger when cast without a target")
    void etbDoesNotTriggerWithoutTarget() {
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0);

        // Resolve creature spell
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        harness.assertOnBattlefield(player1, "Awakener Druid");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Two Awakener Druids animating different Forests - removing one only reverts one")
    void twoDruidsAnimateDifferentForests() {
        Forest forest1Card = new Forest();
        Forest forest2Card = new Forest();
        harness.addToBattlefield(player1, forest1Card);
        harness.addToBattlefield(player1, forest2Card);

        // Cast first Druid targeting first Forest
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        UUID forest1Id = harness.getGameData().playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getId().equals(forest1Card.getId()))
                .findFirst().orElseThrow().getId();
        harness.castCreature(player1, 0, 0, forest1Id);
        resolveAllTriggers();

        // Cast second Druid targeting second Forest
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        UUID forest2Id = harness.getGameData().playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getId().equals(forest2Card.getId()))
                .findFirst().orElseThrow().getId();
        harness.castCreature(player1, 0, 0, forest2Id);
        resolveAllTriggers();

        GameData gd = harness.getGameData();
        assertThat(gd.animatedByFloatingEffect(forest1Id)).isTrue();
        assertThat(gd.animatedByFloatingEffect(forest2Id)).isTrue();

        // Destroy the first Druid
        List<Permanent> druids = findPermanents(player1, "Awakener Druid");
        harness.inMutationScope(
                () -> harness.getPermanentRemovalService().tryDestroyPermanent(gd, druids.getFirst()));

        // First Forest should revert, second should remain animated
        Permanent forest1 = gqs.findPermanentById(gd, forest1Id);
        Permanent forest2 = gqs.findPermanentById(gd, forest2Id);

        assertThat(gd.animatedByFloatingEffect(forest1.getId())).isFalse();
        assertThat(gd.animatedByFloatingEffect(forest2.getId())).isTrue();
        assertThat(gqs.getEffectivePower(gd, forest2)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, forest2)).isEqualTo(5);
    }

    @Test
    @DisplayName("Opponent's Forest can be animated without changing its controller")
    void animatesOpponentsForest() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        UUID forestId = harness.getPermanentId(player2, "Forest");

        harness.castCreature(player1, 0, forestId);
        resolveAllTriggers();

        Permanent forest = findPermanent(player2, "Forest");
        assertThat(gqs.isCreature(gd, forest)).isTrue();
        assertThat(gqs.getEffectivePower(gd, forest)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, forest)).isEqualTo(5);
        assertThat(gqs.getEffectiveColors(gd, forest)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("Removing the second Druid preserves the first Druid's animation of the same Forest")
    void overlappingAnimationsRemainGreenUntilBothDruidsLeave() {
        harness.addToBattlefield(player1, new Forest());
        UUID forestId = harness.getPermanentId(player1, "Forest");
        for (int i = 0; i < 2; i++) {
            harness.setHand(player1, List.of(new AwakenerDruid()));
            harness.addMana(player1, ManaColor.GREEN, 3);
            harness.castCreature(player1, 0, forestId);
            resolveAllTriggers();
        }
        List<Permanent> druids = findPermanents(player1, "Awakener Druid");
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToHand(gd, druids.getLast()));

        Permanent forest = findPermanent(player1, "Forest");
        assertThat(gqs.isCreature(gd, forest)).isTrue();
        assertThat(gqs.getEffectivePower(gd, forest)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, forest)).isEqualTo(5);
        assertThat(gqs.getEffectiveColors(gd, forest)).containsExactly(CardColor.GREEN);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToHand(gd, druids.getFirst()));
        assertThat(gqs.isCreature(gd, forest)).isFalse();
        assertThat(gqs.getEffectiveColors(gd, forest)).isEmpty();
    }

    @Test
    @DisplayName("A blue Forest becomes only green while animated and is blue again after the Druid leaves")
    void greenReplacesPreviousColor() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new Thoughtlace()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, forest.getId());
        assertThat(gqs.getEffectiveColors(gd, forest)).containsExactly(CardColor.BLUE);

        castDruidTargeting(forest);

        assertThat(gqs.isCreature(gd, forest)).isTrue();
        assertThat(gqs.getEffectiveColors(gd, forest)).containsExactly(CardColor.GREEN);

        Permanent druid = findPermanent(player1, "Awakener Druid");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, druid));
        assertThat(gqs.getEffectiveColors(gd, forest)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("Dryad Arbor is a legal Forest and keeps its land and creature types while becoming a 4/5 Treefolk")
    void animatesForestByLandTypeKeepingItsTypes() {
        Permanent arbor = harness.addToBattlefieldAndReturn(player1, new DryadArbor());

        castDruidTargeting(arbor);

        assertThat(gqs.getEffectivePower(gd, arbor)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, arbor)).isEqualTo(5);
        assertThat(gqs.getEffectiveCardTypes(gd, arbor)).contains(CardType.LAND, CardType.CREATURE);
        assertThat(gqs.getEffectiveSubtypes(gd, arbor))
                .contains(CardSubtype.FOREST, CardSubtype.DRYAD, CardSubtype.TREEFOLK);
    }

    @Test
    @DisplayName("A Forest that entered this turn can't tap for mana once it is animated")
    void newlyEnteredForestHasSummoningSickness() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.setSummoningSick(true);

        castDruidTargeting(forest);

        assertThatThrownBy(() -> harness.tapPermanent(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The ability is not put on the stack when the only land is not a Forest")
    void nonForestLandIsNotALegalTarget() {
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Awakener Druid");
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.isCreature(gd, island)).isFalse();
    }

    @Test
    @DisplayName("The Forest stops being a creature when the Druid phases out")
    void forestRevertsWhenDruidPhasesOut() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        castDruidTargeting(forest);
        assertThat(gqs.isCreature(gd, forest)).isTrue();

        harness.setHand(player1, List.of(new RealityRipple()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Awakener Druid"));

        harness.assertNotOnBattlefield(player1, "Awakener Druid");
        assertThat(gqs.isCreature(gd, forest)).isFalse();
        assertThat(gqs.getEffectiveColors(gd, forest)).isEmpty();
    }

    private void castDruidTargeting(Permanent forest) {
        harness.setHand(player1, List.of(new AwakenerDruid()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castCreature(player1, 0, forest.getId());
        resolveAllTriggers();
    }
}
