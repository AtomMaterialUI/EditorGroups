package krasa.editorGroups.support

/**
 * Orders items so that those sharing a Displayed Group key (a Tab Group) are adjacent.
 *
 * Tab Groups are ordered by first appearance and the order inside a group is preserved.
 * Ungrouped Tabs (null key, or a key used by a single item) keep their relative order and go last.
 */
object TabGroupOrdering {
  fun <T> order(items: List<T>, keyOf: (T) -> String?): List<T> {
    val keys = items.map(keyOf)
    val counts = keys.filterNotNull().groupingBy { it }.eachCount()

    val groups = LinkedHashMap<String, MutableList<T>>()
    val ungrouped = mutableListOf<T>()

    items.forEachIndexed { index, item ->
      val key = keys[index]
      if (key != null && (counts[key] ?: 0) > 1) {
        groups.getOrPut(key) { mutableListOf() }.add(item)
      } else {
        ungrouped.add(item)
      }
    }

    return groups.values.flatten() + ungrouped
  }
}
