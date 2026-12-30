package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PayLifeEqualToSpellManaValueCost;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Picks the rules of where a cast is made from ({@link CastSourceRules}). */
@Component
@RequiredArgsConstructor
class CastSources {

    private final HandCastRules handCastRules;
    private final CommandCastRules commandCastRules;
    private final ResolutionCastRules resolutionCastRules;
    private final LibraryTopCastRules libraryTopCastRules;
    private final ExileCastRules exileCastRules;
    private final OutsideGameCastRules outsideGameCastRules;
    private final GraveyardCastRules graveyardCastRules;
    private final BattlefieldCastRules battlefieldCastRules;

    /** The rules of {@code source}'s kind, which take that kind and the use of a permission they made themselves. */
    @SuppressWarnings("unchecked")
    <S extends CastSource, U extends SourceCastUse> CastSourceRules<S, U> rulesOf(S source) {
        CastSourceRules<?, ?> rules = switch (source) {
            case CastSource.OwnHand ignored -> handCastRules;
            case CastSource.AnotherPlayersHand ignored -> handCastRules;
            case CastSource.Command ignored -> commandCastRules;
            case CastSource.Library ignored -> resolutionCastRules;
            case CastSource.Hand ignored -> resolutionCastRules;
            case CastSource.GraveyardResolution ignored -> resolutionCastRules;
            case CastSource.Revealed ignored -> resolutionCastRules;
            case CastSource.LibraryTop ignored -> libraryTopCastRules;
            case CastSource.Exile ignored -> exileCastRules;
            case CastSource.OutsideGame ignored -> outsideGameCastRules;
            case CastSource.Graveyard ignored -> graveyardCastRules;
            case CastSource.Battlefield ignored -> battlefieldCastRules;
        };
        return (CastSourceRules<S, U>) rules;
    }

    /** Whether a cast from {@code source} is made through a permission ({@link CastSourceRules#needsPermission}). */
    boolean needsPermission(CastSource source) {
        return rulesOf(source).needsPermission(source);
    }

    /**
     * Completes the move to the stack of the card {@code casterId} casts from {@code source} as {@code spell} ({@link
     * CastSourceRules#stamp}), and stamps it with what an effect that has it cast says about it.
     */
    void stamp(GameData gameData, UUID casterId, StackEntry spell, Card card, CastSource source, SourceCastUse use) {
        rulesOf(source).stamp(gameData, casterId, spell, card, source, use);
        CastSource.ResolutionCast resolution = source.resolution();
        if (resolution != null && resolution.exiledInsteadOfGraveyard()) {
            // "If that spell would be put into a graveyard, exile it instead."
            spell.setExileInsteadOfGraveyard(true);
        }
        if (resolution != null && resolution.castForMadness()) {
            spell.setMadness(true);
        }
    }

    /**
     * How mana may be spent on {@code casterId}'s cast from {@code source} as {@code face} ({@link
     * CastSourceRules#manaSpending}).
     */
    AnyManaSpending manaSpending(GameData gameData, UUID casterId, CastSource source, Card face) {
        return rulesOf(source).manaSpending(gameData, casterId, source, face);
    }

    /** The zone the cost changes of {@code card}'s cast from {@code source} read it as cast from. */
    Zone costChangeZone(CastSource source, Card card) {
        return rulesOf(source).costChangeZone(source, card);
    }

    /** The cost "pay life equal to its mana value rather than its mana cost" for {@code card} (CR 118.9). */
    static HandAlternativeCost lifePermission(GameData gameData, Card card) {
        return HandAlternativeCost.permissionLife(gameData.manaValueOf(card), new PayLifeEqualToSpellManaValueCost());
    }

    /** The list a cast reads {@code card} from ({@link CastSourceRules#takeOut}), empty when there is none. */
    static List<Card> slotOf(Card card) {
        return new ArrayList<>(card == null ? List.of() : List.of(card));
    }
}
