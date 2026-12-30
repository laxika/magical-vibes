package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;

import java.util.List;

/**
 * The cards spliced onto a spell as it is cast (CR 702.47).
 *
 * @param abilities the splice ability used of each card, in the order they were spliced
 * @param names     the names of the cards, which the spell remembers while it is on the stack (Minamo's Meddling)
 */
record SplicedCards(List<SpliceEffect> abilities, List<String> names) {

    static final SplicedCards NONE = new SplicedCards(List.of(), List.of());

    SplicedCards {
        abilities = List.copyOf(abilities);
        names = List.copyOf(names);
    }

    /** The keywords the text of the spliced cards gives the spell. */
    List<Keyword> keywords() {
        return abilities.stream().flatMap(ability -> ability.splicedKeywords().stream()).distinct().toList();
    }
}
