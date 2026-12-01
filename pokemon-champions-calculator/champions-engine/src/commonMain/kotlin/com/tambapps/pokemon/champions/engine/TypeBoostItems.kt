package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.PokeType
import com.tambapps.pokemon.champions.data.Item

/** Held items that boost same-type moves by 1.2x. Ported from getItemBoostType: the type items, Plates and Incenses. */
private val TYPE_BOOST_ITEMS: Map<Item, PokeType> = mapOf(
  Item.DRACO_PLATE to PokeType.DRAGON,
  Item.DRAGON_FANG to PokeType.DRAGON,
  Item.DREAD_PLATE to PokeType.DARK,
  Item.BLACK_GLASSES to PokeType.DARK,
  Item.EARTH_PLATE to PokeType.GROUND,
  Item.SOFT_SAND to PokeType.GROUND,
  Item.FIST_PLATE to PokeType.FIGHTING,
  Item.BLACK_BELT to PokeType.FIGHTING,
  Item.FLAME_PLATE to PokeType.FIRE,
  Item.CHARCOAL to PokeType.FIRE,
  Item.ICICLE_PLATE to PokeType.ICE,
  Item.NEVER_MELT_ICE to PokeType.ICE,
  Item.INSECT_PLATE to PokeType.BUG,
  Item.SILVER_POWDER to PokeType.BUG,
  Item.IRON_PLATE to PokeType.STEEL,
  Item.METAL_COAT to PokeType.STEEL,
  Item.MEADOW_PLATE to PokeType.GRASS,
  Item.ROSE_INCENSE to PokeType.GRASS,
  Item.MIRACLE_SEED to PokeType.GRASS,
  Item.MIND_PLATE to PokeType.PSYCHIC,
  Item.ODD_INCENSE to PokeType.PSYCHIC,
  Item.TWISTED_SPOON to PokeType.PSYCHIC,
  Item.PIXIE_PLATE to PokeType.FAIRY,
  Item.FAIRY_FEATHER to PokeType.FAIRY,
  Item.SKY_PLATE to PokeType.FLYING,
  Item.SHARP_BEAK to PokeType.FLYING,
  Item.SPLASH_PLATE to PokeType.WATER,
  Item.SEA_INCENSE to PokeType.WATER,
  Item.WAVE_INCENSE to PokeType.WATER,
  Item.MYSTIC_WATER to PokeType.WATER,
  Item.SPOOKY_PLATE to PokeType.GHOST,
  Item.SPELL_TAG to PokeType.GHOST,
  Item.STONE_PLATE to PokeType.ROCK,
  Item.ROCK_INCENSE to PokeType.ROCK,
  Item.HARD_STONE to PokeType.ROCK,
  Item.TOXIC_PLATE to PokeType.POISON,
  Item.POISON_BARB to PokeType.POISON,
  Item.ZAP_PLATE to PokeType.ELECTRIC,
  Item.MAGNET to PokeType.ELECTRIC,
  Item.SILK_SCARF to PokeType.NORMAL,
)

fun boostsType(item: Item?, type: PokeType): Boolean = item != null && TYPE_BOOST_ITEMS[item] == type

/**
 * The legendaries' items boosting two types by 1.2x, the species holding them, and the types: ported from
 * getItemDualTypeBoost, whose switch has no break: an item also gives the boost of the cases after its own (e.g. an
 * Adamant Orb boosts Palkia's Water and Dragon moves), which is kept. Champions is Gen 10: Giratina's Griseous Orb
 * (Gen 9+) and Soul Dew (Gen 7+) are these
 */
private val DUAL_TYPE_BOOSTS: List<Triple<Item, Set<String>, Set<PokeType>>> = listOf(
  Triple(Item.ADAMANT_ORB, setOf("Dialga"), setOf(PokeType.STEEL, PokeType.DRAGON)),
  Triple(Item.LUSTROUS_ORB, setOf("Palkia"), setOf(PokeType.WATER, PokeType.DRAGON)),
  Triple(Item.GRISEOUS_ORB, setOf("Giratina"), setOf(PokeType.GHOST, PokeType.DRAGON)),
  Triple(Item.SOUL_DEW, setOf("Latias", "Latios"), setOf(PokeType.DRAGON, PokeType.PSYCHIC)),
  Triple(Item.ADAMANT_CRYSTAL, setOf("Dialga-Origin"), setOf(PokeType.STEEL, PokeType.DRAGON)),
  Triple(Item.LUSTROUS_GLOBE, setOf("Palkia-Origin"), setOf(PokeType.WATER, PokeType.DRAGON)),
  Triple(Item.GRISEOUS_CORE, setOf("Giratina-Origin"), setOf(PokeType.GHOST, PokeType.DRAGON)),
)

/** Whether [item], held by [species], boosts [type] by 1.2x as one of the legendaries' items (see [DUAL_TYPE_BOOSTS]) */
internal fun boostsTypeAsLegendaryItem(item: Item?, species: String, type: PokeType): Boolean {
  val start = DUAL_TYPE_BOOSTS.indexOfFirst { it.first == item }
  if (start == -1) return false
  // the cases from the item's own, falling through: the first whose species matches returns its types
  val match = DUAL_TYPE_BOOSTS.drop(start).firstOrNull { species in it.second } ?: return false
  return type in match.third
}
