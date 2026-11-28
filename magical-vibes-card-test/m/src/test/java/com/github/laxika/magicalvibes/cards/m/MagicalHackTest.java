package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LivingLands;
import com.github.laxika.magicalvibes.cards.l.LordOfAtlantis;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.Tsunami;
import com.github.laxika.magicalvibes.cards.w.Willbender;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MagicalHack.class, GrizzlyBears.class, LordOfAtlantis.class,
        MerfolkOfThePearlTrident.class, Swamp.class, Tsunami.class, Island.class,
        Willbender.class})
class MagicalHackTest extends BaseCardTest {

    @Test
    @DisplayName("Changes a basic land type on a target permanent")
    void changesLandTypeOnTargetPermanent() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);

        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "PLAINS");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.textReplacements(findPermanent(player2, "Grizzly Bears").getId()))
                .containsExactly(new TextReplacement("Swamp", "Plains"));
    }

    @Test
    @DisplayName("Only basic land types may be chosen — a color word is rejected")
    void onlyOffersLandTypes() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);

        assertThatThrownBy(() -> harness.handleListChoice(player1, "BLACK"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A land-type change to a target spell carries onto the permanent it becomes (CR 112.4)")
    void changesLandTypeOnTargetSpellCarriesToPermanent() {
        harness.setHand(player1, List.of(new MagicalHack(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        // Grizzly Bears creature spell goes on the stack (index 1; Magical Hack stays at index 0).
        harness.castCreature(player1, 1);
        UUID grizzlySpellId = gd.stack.getFirst().getCard().getId();

        harness.castAndResolveInstant(player1, 0, grizzlySpellId); // resolve Magical Hack — begins the land-type choice

        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "PLAINS");

        harness.passBothPriorities(); // resolve the Grizzly Bears spell

        assertThat(gd.textReplacements(findPermanent(player1, "Grizzly Bears").getId()))
                .containsExactly(new TextReplacement("Swamp", "Plains"));
    }

    @Test
    @DisplayName("A text change to a face-down spell targeted by its stack id carries onto the face-down permanent")
    void changesTextOnFaceDownSpellCarriesToFaceDownPermanent() {
        Willbender willbender = new Willbender();
        harness.setHand(player1, List.of(new MagicalHack(), willbender));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 1);
        harness.castAndResolveInstant(player1, 0, harness.stackIdOf(willbender));

        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "PLAINS");

        harness.passBothPriorities();

        Permanent faceDown = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isFaceDown)
                .findFirst()
                .orElseThrow();
        assertThat(gd.textReplacements(faceDown.getId()))
                .containsExactly(new TextReplacement("Swamp", "Plains"));
    }

    @Test
    @DisplayName("Changes a basic land permanent's effective type and mana color")
    void changesBasicLandTypeOnTargetPermanent() {
        Permanent swamp = harness.addToBattlefieldAndReturn(player2, new Swamp());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, swamp.getId());

        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "PLAINS");

        assertThat(gqs.effectiveBasicLandTypes(gd, swamp))
                .containsExactly(CardSubtype.PLAINS);

        harness.tapPermanent(player2, 0);

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("A land-type change to a permanent spell rewrites its landwalk ability")
    void changesLandTypeOnTargetSpellChangesItsAbility() {
        harness.setHand(player1, List.of(new MagicalHack(), new LordOfAtlantis()));
        Permanent merfolk = harness.addToBattlefieldAndReturn(player1, new MerfolkOfThePearlTrident());
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 1);
        UUID lordSpellId = gd.stack.getFirst().getCard().getId();

        harness.castAndResolveInstant(player1, 0, lordSpellId);

        harness.handleListChoice(player1, "ISLAND");
        harness.handleListChoice(player1, "SWAMP");
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, merfolk, Keyword.SWAMPWALK)).isTrue();
        assertThat(gqs.hasKeyword(gd, merfolk, Keyword.ISLANDWALK)).isFalse();
    }

    @Test
    @DisplayName("A basic land type change lasts beyond the current turn")
    void landTypeChangeDoesNotExpireAtEndOfTurn() {
        Permanent swamp = harness.addToBattlefieldAndReturn(player2, new Swamp());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, swamp.getId());

        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "PLAINS");
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.effectiveBasicLandTypes(gd, swamp))
                .containsExactly(CardSubtype.PLAINS);
    }

    @Test
    @DisplayName("Rejects choosing the same basic land type as the replacement")
    void cannotReplaceLandTypeWithItself() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.handleListChoice(player1, "SWAMP");

        assertThatThrownBy(() -> harness.handleListChoice(player1, "SWAMP"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Changes the land type in a sorcery's destruction instruction")
    void changesLandTypeInSorceryInstruction() {
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new Island());
        harness.castFromHand(player1, new Tsunami(), "{3}{G}");
        UUID tsunamiSpellId = gd.stack.getLast().getCard().getId();
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, tsunamiSpellId);
        harness.handleListChoice(player1, "ISLAND");
        harness.handleListChoice(player1, "SWAMP");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Swamp");
        harness.assertInGraveyard(player2, "Swamp");
        harness.assertOnBattlefield(player2, "Island");
    }

    @Test
    @DisplayName("Changing a recipient's text does not change landwalk granted by another permanent")
    void doesNotChangeGrantedLandwalkOnRecipient() {
        harness.addToBattlefield(player1, new LordOfAtlantis());
        Permanent merfolk = harness.addToBattlefieldAndReturn(player1, new MerfolkOfThePearlTrident());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, merfolk.getId());
        harness.handleListChoice(player1, "ISLAND");
        harness.handleListChoice(player1, "SWAMP");

        assertThat(gqs.hasKeyword(gd, merfolk, Keyword.ISLANDWALK)).isTrue();
        assertThat(gqs.hasKeyword(gd, merfolk, Keyword.SWAMPWALK)).isFalse();
    }

    @Test
    @DisplayName("Changing Forest to Island on Living Lands animates Islands instead of Forests")
    @CardUsed({LivingLands.class, Forest.class})
    void changesLandTypeLivingLandsAnimates() {
        Permanent livingLands = harness.addToBattlefieldAndReturn(player1, new LivingLands());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThat(gqs.isCreature(gd, forest)).isTrue();
        assertThat(gqs.isCreature(gd, island)).isFalse();

        harness.castAndResolveInstant(player1, 0, livingLands.getId());
        harness.handleListChoice(player1, "FOREST");
        harness.handleListChoice(player1, "ISLAND");

        assertThat(gqs.isCreature(gd, forest)).isFalse();
        assertThat(gqs.isCreature(gd, island)).isTrue();
        assertThat(gqs.getEffectivePower(gd, island)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, island)).isEqualTo(1);
        assertThat(gqs.isLand(gd, island)).isTrue();
    }

    @Test
    @DisplayName("Successive text changes compose on a basic land")
    void successiveLandTypeChangesCompose() {
        Permanent swamp = harness.addToBattlefieldAndReturn(player2, new Swamp());
        harness.setHand(player1, List.of(new MagicalHack(), new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, swamp.getId());
        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "PLAINS");
        harness.castAndResolveInstant(player1, 0, swamp.getId());
        harness.handleListChoice(player1, "PLAINS");
        harness.handleListChoice(player1, "FOREST");

        assertThat(gqs.effectiveBasicLandTypes(gd, swamp)).containsExactly(CardSubtype.FOREST);
        harness.tapPermanent(player2, 0);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isZero();
    }
}
