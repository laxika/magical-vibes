package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MaestrosAscendancy;
import com.github.laxika.magicalvibes.cards.s.SweetOblivion;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A cast naming objects for a cost under a {@link CostKey} the cast doesn't list is refused before anything is paid
 * (CR 601.2h), whichever zone it is cast from; a kicker's and a buyback's objects are named apart from the spell's
 * own, so each cost is paid with its own objects.
 */
@CardUsed({BonecrusherGiant.class, Forest.class, GrizzlyBears.class, MaestrosAscendancy.class, SweetOblivion.class,
        ThinkTwice.class})
@DisplayName("Casts naming a keyed cost payment")
class KeyedCostPaymentCastTest extends BaseCardTest {

    private Permanent creature;

    @BeforeEach
    void mainPhaseWithACreature() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        creature = addCreatureReady(player1, new GrizzlyBears());
    }

    @Test
    @DisplayName("A cast from hand paying a cost the spell doesn't have is refused and pays nothing")
    void handCastRefused() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        CastRequest request = CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.of(CostKey.Group.ADDITIONAL, 0), creature.getId())).build();

        assertThatThrownBy(() -> gs.playCard(gd, player1, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost ADDITIONAL 0 to pay");

        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A flashback cast paying a permission cost it doesn't have is refused and pays nothing")
    void graveyardCastRefused() {
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        CastRequest request = CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.of(CostKey.Group.PERMISSION, 0), creature.getId())).build();

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost PERMISSION 0 to pay");

        harness.assertInGraveyard(player1, "Think Twice");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
    }

    @Test
    @DisplayName("An escape's graveyard exiles are named in the graveyard as it is once the escaping card has left it")
    void escapeExilesCountTheGraveyardWithoutTheCard() {
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new SweetOblivion(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(player2.getId())
                .pay(CostPayment.graveyardCards(CostKey.permission(0), List.of(0, 1, 2, 3))).build());

        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getCard().getName()).isEqualTo("Sweet Oblivion"));
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(4)
                .allSatisfy(card -> assertThat(card.getName()).isEqualTo("Grizzly Bears"));
    }

    @Test
    @DisplayName("An Adventure cast from a graveyard pays its permission's sacrifice with the permanent keyed to it")
    void graveyardAdventureCastPaysKeyedPermissionCost() {
        harness.addToBattlefield(player1, new MaestrosAscendancy());
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new BonecrusherGiant()));
        harness.addMana(player1, ManaColor.RED, 2);

        gs.playAdventureCardFromGraveyard(gd, player1, 0, 0, player2.getId(), List.of(), null,
                CastCostChoices.NONE, List.of(CostPayment.permanent(CostKey.permission(0), creature.getId())));

        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getCard().getName()).isEqualTo("Stomp"));
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A spell sacrificing a land for its own cost and another for its kicker sacrifices each land named")
    void ownAndKickerSacrificesPayWithTheirOwnLands() {
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent kickerLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(landSacrificingSorcery(
                new KickerEffect(new PermanentIsLandPredicate(), "a land"))));
        harness.addMana(player1, ManaColor.RED, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.permanent(CostKey.additional(0), ownLand.getId()))
                .pay(CostPayment.permanent(CostKey.kicker(0), kickerLand.getId())).build());

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownLand, kickerLand);
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest", "Forest");
    }

    @Test
    @DisplayName("One land tapped for the kicker is then sacrificed for the spell's own cost (CR 601.2h)")
    void oneLandTappedForKickerThenSacrificedForOwnCost() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(landSacrificingSorcery(
                KickerEffect.tap(new PermanentIsLandPredicate(), "an untapped land"))));
        harness.addMana(player1, ManaColor.RED, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.permanent(CostKey.additional(0), land.getId()))
                .pay(CostPayment.permanent(CostKey.kicker(0), land.getId())).build());

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isKicked()).isTrue());
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(land);
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
    }

    @Test
    @DisplayName("Naming one land for both the spell's own sacrifice and its kicker's is refused and pays nothing")
    void oneLandForOwnAndKickerSacrificeIsRefused() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(landSacrificingSorcery(
                new KickerEffect(new PermanentIsLandPredicate(), "a land"))));
        harness.addMana(player1, ManaColor.RED, 1);
        CastRequest request = CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.permanent(CostKey.additional(0), land.getId()))
                .pay(CostPayment.permanent(CostKey.kicker(0), land.getId())).build();

        assertThatThrownBy(() -> gs.playCard(gd, player1, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The costs KICKER 0 and ADDITIONAL 0 can't both be paid with one object");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("A spell sacrificing a land for its own cost and another for its buyback sacrifices each land named")
    void ownAndBuybackSacrificesPayWithTheirOwnLands() {
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent buybackLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(landSacrificingSorcery(
                new BuybackEffect(new PermanentIsLandPredicate(), "a land"))));
        harness.addMana(player1, ManaColor.RED, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).buyback(true)
                .pay(CostPayment.permanent(CostKey.additional(0), ownLand.getId()))
                .pay(CostPayment.permanent(CostKey.buyback(0), buybackLand.getId())).build());

        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getCard().getName()).isEqualTo("Land Offering"));
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownLand, buybackLand);
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest", "Forest");
    }

    @Test
    @DisplayName("A kicker's sacrifice keyed to an additional cost the spell doesn't have is refused and pays nothing")
    void kickerSacrificeUnderAnAdditionalKeyIsRefused() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Card spell = new Card();
        spell.setName("Kicked Gift");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{R}");
        spell.addStaticEffect(new KickerEffect(new PermanentIsLandPredicate(), "a land"));
        spell.addSpellEffect(new GainLifeEffect(1));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);
        CastRequest request = CastRequest.forCard(0).kicked(true)
                .pay(CostPayment.permanent(CostKey.additional(0), land.getId())).build();

        assertThatThrownBy(() -> gs.playCard(gd, player1, request)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost ADDITIONAL 0 to pay");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
    }

    /**
     * A sorcery, {R}: "As an additional cost to cast this spell, sacrifice a land. You gain 1 life.", with
     * {@code optionalCost}, a kicker or a buyback.
     */
    private static Card landSacrificingSorcery(CardEffect optionalCost) {
        Card spell = new Card();
        spell.setName("Land Offering");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{R}");
        spell.addCastingCost(new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land"));
        spell.addStaticEffect(optionalCost);
        spell.addSpellEffect(new GainLifeEffect(1));
        return spell;
    }
}
