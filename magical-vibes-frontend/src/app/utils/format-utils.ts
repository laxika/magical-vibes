/**
 * Enum values whose printed name isn't their words in title case: subtypes with an apostrophe or a hyphen, and the
 * creature type Locus, which shares its name with the land type.
 */
const IRREGULAR_ENUM_NAMES: Record<string, string> = {
  ASSEMBLY_WORKER: 'Assembly-Worker',
  CTAN: "C'tan",
  EL_AURIAN: 'El-Aurian',
  JEMHADAR: "Jem'Hadar",
  LOCUS_CREATURE: 'Locus',
  NAKUHL: "Na'kuhl",
  POWER_PLANT: 'Power-Plant',
  SERRAS_REALM: "Serra's Realm",
  SHIAR: "Shi'ar",
  ULAMOGS: "Ulamog's",
  URZAS: "Urza's",
  VAU_NAKAT: "Vau-N'Akat",
};

/**
 * Formats a SCREAMING_SNAKE_CASE enum value to Title Case.
 * e.g. "LEGENDARY_CREATURE" → "Legendary Creature"
 */
export function formatEnumName(s: string): string {
  return IRREGULAR_ENUM_NAMES[s] ?? s.split('_').map(w => w.charAt(0) + w.slice(1).toLowerCase()).join(' ');
}

/**
 * Formats a list of keyword enum values to a comma-separated display string.
 * e.g. ["FIRST_STRIKE", "FLYING"] → "First strike, Flying"
 */
export function formatKeywords(keywords: string[]): string {
  return keywords.map(k => k.charAt(0) + k.slice(1).toLowerCase().replaceAll('_', ' ')).join(', ');
}

export function distinctGrantedAbilityTexts(abilities: { text: string }[]): string[] {
  return [...new Set(abilities.map(ability => ability.text))];
}

/**
 * True when the card carries the given type, whether as its main type or as one of
 * its additional types (e.g. an Artifact Creature is both ARTIFACT and CREATURE).
 */
export function hasCardType(card: { type: string; additionalTypes?: string[] }, type: string): boolean {
  return card.type === type || (card.additionalTypes ?? []).includes(type);
}

/**
 * Formats a card's full type line, e.g. "Legendary Creature — Elf Warrior".
 */
export function formatTypeLine(card: { supertypes?: string[]; type: string; subtypes?: string[] }): string {
  const supertypes = (card.supertypes ?? []).map(s => formatEnumName(s));
  const mainType = [...supertypes, formatEnumName(card.type)].join(' ');
  const subtypes = (card.subtypes ?? []).map(s => formatEnumName(s));
  if (subtypes.length > 0) {
    return `${mainType} — ${subtypes.join(' ')}`;
  }
  return mainType;
}
