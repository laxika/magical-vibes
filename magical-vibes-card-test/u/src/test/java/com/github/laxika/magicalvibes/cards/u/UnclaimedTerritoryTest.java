package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.d.DuskborneSkymarcher;
import com.github.laxika.magicalvibes.cards.i.InspiringCleric;
import com.github.laxika.magicalvibes.cards.r.Rile;
import com.github.laxika.magicalvibes.cards.s.SunbirdsInvocation;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({UnclaimedTerritory.class, DuskborneSkymarcher.class, InspiringCleric.class,
        Rile.class, SunbirdsInvocation.class})
class UnclaimedTerritoryTest extends BaseCardTest {

    @Test
    void playingLandChoosesCreatureTypeWithoutUsingStack() {
        harness.setHand(player1, List.of(new UnclaimedTerritory()));

        harness.playLand(player1, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "CLERIC");
        Permanent territory = findPermanent(player1, "Unclaimed Territory");
        assertThat(territory.getChosenSubtype()).isEqualTo(CardSubtype.CLERIC);
        assertThat(territory.isTapped()).isFalse();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player1, List.of(new InspiringCleric()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Inspiring Cleric");
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedManaTotal(new ManaRestriction.SubtypeCreatureSpells(CardSubtype.CLERIC)::equals)).isZero();
    }

    @Test
    void restrictedColoredManaPaysGenericCreatureCost() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.VAMPIRE);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "BLUE");
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player1, List.of(new InspiringCleric()));

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedManaTotal(new ManaRestriction.SubtypeCreatureSpells(CardSubtype.VAMPIRE)::equals)).isZero();
    }

    @Test
    void producedRestrictedManaCannotPayForNoncreatureSpell() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.VAMPIRE);
        Permanent vampire = harness.addToBattlefieldAndReturn(player1, new DuskborneSkymarcher());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "RED");
        harness.setHand(player1, List.of(new Rile()));

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, vampire.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void producedRestrictedManaCannotPayForVampireActivatedAbility() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.VAMPIRE);
        Permanent vampire = harness.addToBattlefieldAndReturn(player1, new DuskborneSkymarcher());
        vampire.setSummoningSick(false);
        vampire.setAttacking(true);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, vampire.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(vampire.isTapped()).isFalse();
    }

    @Test
    void colorlessManaPaysForNoncreatureSpell() {
        harness.addToBattlefield(player1, new UnclaimedTerritory());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.setHand(player1, List.of(new SunbirdsInvocation()));

        harness.castEnchantment(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    private static Card createCreature(String name, String manaCost, CardColor color, CardSubtype... subtypes) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setColor(color);
        card.setPower(2);
        card.setToughness(2);
        card.setSubtypes(List.of(subtypes));
        return card;
    }

    @Test
    @DisplayName("Tapping with first ability adds colorless mana")
    void tappingForColorlessMana() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.PIRATE);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(territory.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty(); // mana ability does not use the stack
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("Tapping with second ability prompts for mana color choice")
    void tappingForRestrictedManaPromptsColorChoice() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.DINOSAUR);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(territory.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty(); // mana ability does not use the stack
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
    }

    @Test
    @DisplayName("Choosing a color adds mana to the subtype creature mana pool")
    void choosingColorAddsRestrictedMana() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.MERFOLK);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        // Regular blue mana should NOT have increased
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(0);
        // Subtype creature mana for MERFOLK should have 1 blue
        assertThat(pool.getRestrictedMana(new ManaRestriction.SubtypeCreatureSpells(CardSubtype.MERFOLK)::equals, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Mana from second ability can be used to cast a creature spell of the chosen type")
    void manaCanCastCreatureOfChosenType() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.VAMPIRE);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeCreatureSpells(CardSubtype.VAMPIRE).applyTo(pool, ManaColor.WHITE, 1);
        new ManaRestriction.SubtypeCreatureSpells(CardSubtype.VAMPIRE).applyTo(pool, ManaColor.COLORLESS, 2);

        Card vampire = createCreature("Test Vampire", "{2}{W}", CardColor.WHITE, CardSubtype.VAMPIRE);
        harness.setHand(player1, List.of(vampire));

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Test Vampire");
    }

    @Test
    @DisplayName("Mana from second ability cannot be used to cast a creature spell of a different type")
    void manaCannotCastCreatureOfDifferentType() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.VAMPIRE);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeCreatureSpells(CardSubtype.VAMPIRE).applyTo(pool, ManaColor.GREEN, 1);

        Card elf = createCreature("Test Elf", "{G}", CardColor.GREEN, CardSubtype.ELF);
        harness.setHand(player1, List.of(elf));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Mana from second ability cannot be used to cast a non-creature spell")
    void manaCannotCastNonCreatureSpell() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.VAMPIRE);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeCreatureSpells(CardSubtype.VAMPIRE).applyTo(pool, ManaColor.RED, 1);

        Card instant = new Card();
        instant.setName("Test Bolt");
        instant.setType(CardType.INSTANT);
        instant.setManaCost("{R}");
        instant.setColor(CardColor.RED);
        harness.setHand(player1, List.of(instant));

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Restricted mana supplements regular mana for casting creature of chosen type")
    void restrictedManaSupplementsRegularMana() {
        Permanent territory = harness.addToBattlefieldAndReturn(player1, new UnclaimedTerritory());
        territory.setChosenSubtype(CardSubtype.DINOSAUR);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        pool.add(ManaColor.GREEN, 1);
        new ManaRestriction.SubtypeCreatureSpells(CardSubtype.DINOSAUR).applyTo(pool, ManaColor.COLORLESS, 1);

        Card dino = createCreature("Test Dinosaur", "{1}{G}", CardColor.GREEN, CardSubtype.DINOSAUR);
        harness.setHand(player1, List.of(dino));

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Test Dinosaur");
    }
}
