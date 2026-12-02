package com.tambapps.pokemon

import com.tambapps.pokemon.util.PrefixTrie

object PokemonNormalizer {

  // Initialize the prefix trie with Pokemon forms that need prefix matching
  private val prefixTrie = PrefixTrie().apply {
    insert("aegislash")
    insert("castform")
    insert("urshifu")
    insert("indeedee")
    insert("oinkologne")
    insert("meowstic")
    insert("ogerpon")
    insert("oricorio")
    insert("ursaluna")
    insert("rotom")
    insert("terapagos")
    insert("zamazenta")
    insert("zacian")
    insert("necrozma")
    insert("calyrex")
    insert("kyurem")
    insert("tatsugiri")
    insert("pyroar")
    insert("basculegion")
    // forms changed for the rest of the battle, which a later switch-in shows
    insert("palafin")
    insert("mimikyu")
    insert("eiscue")
    insert("groudon")
    insert("kyogre")
    insert("zygarde")
    // forms hidden at team preview (e.g. Dudunsparce-*)
    insert("dudunsparce")
    insert("gourgeist")
    insert("pumpkaboo")
    insert("vivillon")
  }

  /**
   * The Pokémon whose forms only change their look: same stats, types and moves (e.g. Alcremie-Ruby-Cream, Vivillon-Polar).
   * Squawkabilly's plumages are among them although their ability pools differ a little, a player seeing one Pokémon
   */
  private val COSMETIC_FORMS_POKEMONS = listOf(
    "alcremie", "deerling", "dudunsparce", "flabebe", "florges", "furfrou", "gastrodon", "magearna", "maushold",
    "poltchageist", "polteageist", "sawsbuck", "shellos", "sinistcha", "sinistea", "squawkabilly", "unown", "vivillon",
    "zarude",
  )

  /** The Pokémon whose form Showdown hides at team preview, showing e.g. Gourgeist-* whatever its size */
  private val HIDDEN_AT_TEAM_PREVIEW_POKEMONS = setOf(
    "arceus", "dudunsparce", "gourgeist", "pumpkaboo", "silvally", "urshifu", "xerneas",
  )

  fun pretty(s: String) = buildString {
    val first = s.first()
    append(if (first.isLetter()) first.uppercase() else first)
    for (i in 1 until s.length) {
      val last = s[i - 1]
      val current = s[i]
      if (current == '-') {
        continue
      }
      append(if (last == '-') " ${current.uppercase()}" else current.toString())
    }
  }

  fun matches(p1: String, p2: String) = normalize(p1) == normalize(p2)

  fun baseMatches(p1: String, p2: String) = normalizeToBase(p1) == normalizeToBase(p2)

  fun normalize(s: String): String = s.lowercase().replace(' ', '-')

  /**
   * Whether two names are the same Pokémon for a player, e.g. a filter: only cosmetic forms are ignored, unlike
   * [baseMatches] which also merges different Pokémon of a species (Rotom-Wash and Rotom-Heat, Indeedee and Indeedee-F)
   */
  fun cosmeticMatches(p1: String, p2: String) = normalizeIgnoringCosmetics(p1) == normalizeIgnoringCosmetics(p2)

  /**
   * Whether a team preview name is a Pokémon: as [cosmeticMatches], or the team preview hiding the Pokémon's form
   * (e.g. Gourgeist-*, or Gourgeist once the "-*" removed, is any Gourgeist size)
   */
  fun teamPreviewMatches(teamPreviewName: String, name: String): Boolean {
    val previewed = normalizeIgnoringCosmetics(teamPreviewName)
    val other = normalizeIgnoringCosmetics(name)
    return previewed == other || previewed in HIDDEN_AT_TEAM_PREVIEW_POKEMONS && other.startsWith("$previewed-")
  }

  /** The name without its cosmetic form (e.g. alcremie for Alcremie-Ruby-Cream), nor the team preview's "-*" */
  fun normalizeIgnoringCosmetics(input: String): String {
    val s = normalize(input).removeSuffix("-*")
    // a Mega isn't a cosmetic form, e.g. of Pyroar
    if (s.endsWith("-mega") || s.contains("-mega-")) return s
    return COSMETIC_FORMS_POKEMONS.firstOrNull { s.startsWith("$it-") } ?: s
  }

  fun normalizeToBase(input: String): String {
    val s = normalize(input)

    // First, try prefix matching using the trie (O(m) where m is input length)
    val prefixMatch = prefixTrie.findLongestPrefixMatch(s)
    if (prefixMatch != null) {
      return prefixMatch
    }

    // Then handle suffix patterns (still O(1) constant time checks)
    return when {
      !s.contains("-") -> s
      s.endsWith("-hisui")
          || s.endsWith("-galar")
          || s.endsWith("-alola") -> s.dropLast(6)
      s.endsWith("-incarnate") -> s.dropLast(10)
      // because of Tauros-Paldea-Aqua
      s.contains("-paldea") -> s.substringBefore("-paldea")
      // only Floette-Eternal can mega evolve, and it is a different pokemon than Floette (other stats)
      s == "floette-mega" -> "floette-eternal"
      // Greninja with Battle Bond, which Mega Evolves into Greninja's Mega too
      s == "greninja-bond" -> "greninja"
      s.endsWith("-mega") || s.contains("-mega-") -> s.substringBefore("-mega")
      else -> s
    }
  }
}