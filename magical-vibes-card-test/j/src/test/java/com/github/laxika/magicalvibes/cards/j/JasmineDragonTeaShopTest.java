package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.s.SokkaLateralStrategist;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JasmineDragonTeaShop.class, SokkaLateralStrategist.class})
class JasmineDragonTeaShopTest extends BaseCardTest {

    @Test
    @DisplayName("First ability adds one colorless mana")
    void tappingForColorlessMana() {
        Permanent shop = addReadyShop();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(shop.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Second ability adds one mana restricted to Ally spells and abilities")
    void tappingForRestrictedAnyColorMana() {
        Permanent shop = addReadyShop();

        harness.activateAbility(player1, 0, 1, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(shop.isTapped()).isTrue();
        assertThat(pool.get(ManaColor.BLUE)).isZero();
        assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.ALLY), ManaColor.BLUE))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Restricted mana can cast an Ally but not a non-Ally spell")
    void restrictedManaCanCastOnlyAllySpells() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.ALLY).applyTo(pool, ManaColor.WHITE, 1);

        harness.setHand(player1, List.of(createCreature("Test Elf", "{W}", CardColor.WHITE, CardSubtype.ELF)));
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.ALLY).applyTo(pool, ManaColor.WHITE, 1);
        harness.setHand(player1, List.of(createCreature("Test Ally", "{W}", CardColor.WHITE, CardSubtype.ALLY)));
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Restricted mana can pay for an Ally source ability but not a non-Ally source ability")
    void restrictedManaCanPayOnlyAllySourceAbilities() {
        Card ally = createCreatureWithAbility("Test Ally", CardSubtype.ALLY);
        Card elf = createCreatureWithAbility("Test Elf", CardSubtype.ELF);
        harness.addToBattlefield(player1, ally);
        harness.addToBattlefield(player1, elf);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.ALLY).applyTo(pool, ManaColor.WHITE, 1);

        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 1);
        new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.ALLY).applyTo(pool, ManaColor.WHITE, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Third ability creates a 1/1 white Ally token")
    void createsAllyToken() {
        Permanent shop = addReadyShop();
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Ally");
        assertThat(token.getCard().getPower()).isEqualTo(1);
        assertThat(token.getCard().getToughness()).isEqualTo(1);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.WHITE);
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.ALLY);
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(shop.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Mana produced by the shop pays an Ally spell's hybrid mana cost")
    void producedManaPaysForAllySpell() {
        addReadyShop();
        harness.setHand(player1, List.of(new SokkaLateralStrategist()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "BLUE");
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Sokka, Lateral Strategist");
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.ALLY), ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Ally-restricted mana cannot pay the shop's token ability")
    void restrictedManaCannotPayTokenAbility() {
        Permanent shop = addReadyShop();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.ALLY).applyTo(gd.playerManaPools.get(player1.getId()), ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(shop.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Ally");
    }

    @Test
    @DisplayName("Token creation uses the stack and accepts colored mana for its generic cost")
    void tokenAppearsOnlyWhenAbilityResolves() {
        addReadyShop();
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.activateAbility(player1, 0, 2, null, null);

        assertThat(gd.stack).hasSize(1);
        harness.assertNotOnBattlefield(player1, "Ally");
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Ally");
        assertThat(token.isTapped()).isFalse();
        assertThat(token.isSummoningSick()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().isToken()).hasSize(1);
        harness.assertNotOnBattlefield(player2, "Ally");
    }

    @Test
    @DisplayName("A tapped shop cannot activate another ability")
    void abilitiesShareTapCost() {
        addReadyShop();
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addReadyShop() {
        Permanent shop = harness.addToBattlefieldAndReturn(player1, new JasmineDragonTeaShop());
        shop.setSummoningSick(false);
        return shop;
    }

    private static Card createCreature(String name, String manaCost, CardColor color, CardSubtype subtype) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setColor(color);
        card.setPower(2);
        card.setToughness(2);
        card.setSubtypes(List.of(subtype));
        return card;
    }

    private static Card createCreatureWithAbility(String name, CardSubtype subtype) {
        Card card = createCreature(name, "{2}", CardColor.WHITE, subtype);
        card.addActivatedAbility(new ActivatedAbility(
                false, "{W}", List.of(new GainLifeEffect(1)), "{W}: You gain 1 life."));
        return card;
    }
}
