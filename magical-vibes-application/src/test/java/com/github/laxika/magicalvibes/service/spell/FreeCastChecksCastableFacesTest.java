package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.a.AltarsReap;
import com.github.laxika.magicalvibes.cards.a.Assassinate;
import com.github.laxika.magicalvibes.cards.d.DrannithMagistrate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.r.RimrockKnight;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The faces a card can be cast as while an effect resolves")
class FreeCastChecksCastableFacesTest extends BaseCardTest {

    private Set<SpellFace> faces(Card card, Zone zone, int genericCost, Predicate<Card> admits) {
        return GameTestEngineContext.get().getBean(FreeCastChecks.class)
                .castableFaces(gd, player1.getId(), card, zone, genericCost, admits);
    }

    private Set<SpellFace> freeFromLibrary(Card card) {
        return faces(card, Zone.LIBRARY, 0, face -> true);
    }

    @Test
    @DisplayName("A land is no spell")
    void landIsNoSpell() {
        assertThat(freeFromLibrary(new Forest())).isEmpty();
    }

    @Test
    @DisplayName("Only the faces the effect admits count, each by its own characteristics (CR 716.3a)")
    void onlyAdmittedFacesCount() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThat(freeFromLibrary(new RimrockKnight())).hasSize(2).contains(SpellFace.CARD);
        assertThat(faces(new RimrockKnight(), Zone.LIBRARY, 0, face -> face.hasType(CardType.INSTANT)))
                .hasSize(1).doesNotContain(SpellFace.CARD);
    }

    @Test
    @DisplayName("A spell with no legal target can't be cast (CR 601.2c)")
    void spellWithoutTargetIsLeftOut() {
        assertThat(freeFromLibrary(new Assassinate())).isEmpty();

        harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).tap();
        assertThat(freeFromLibrary(new Assassinate())).containsExactly(SpellFace.CARD);
    }

    @Test
    @DisplayName("A mandatory additional cost must be payable")
    void additionalCostMustBePayable() {
        assertThat(freeFromLibrary(new AltarsReap())).isEmpty();

        harness.addToBattlefield(player1, new GrizzlyBears());
        assertThat(freeFromLibrary(new AltarsReap())).containsExactly(SpellFace.CARD);
    }

    @Test
    @DisplayName("A cost increase must be payable (CR 601.2f)")
    void costIncreaseMustBePayable() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        assertThat(freeFromLibrary(new Pyroclasm())).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(freeFromLibrary(new Pyroclasm())).containsExactly(SpellFace.CARD);
    }

    @Test
    @DisplayName("The generic mana paid rather than the mana cost must be payable")
    void genericCostMustBePayable() {
        assertThat(faces(new Pyroclasm(), Zone.LIBRARY, 1, face -> true)).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(faces(new Pyroclasm(), Zone.LIBRARY, 1, face -> true)).containsExactly(SpellFace.CARD);
    }

    @Test
    @DisplayName("A restriction on casting from the card's zone stops it there and not elsewhere")
    void zoneRestrictionCounts() {
        harness.addToBattlefield(player2, new DrannithMagistrate());

        assertThat(freeFromLibrary(new Pyroclasm())).isEmpty();
        assertThat(faces(new Pyroclasm(), Zone.EXILE, 0, face -> true)).isEmpty();
        assertThat(faces(new Pyroclasm(), Zone.HAND, 0, face -> true)).containsExactly(SpellFace.CARD);
    }
}
