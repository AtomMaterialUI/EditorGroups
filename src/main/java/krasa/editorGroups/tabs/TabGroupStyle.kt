package krasa.editorGroups.tabs

/** How a Tab Group is drawn around its tabs. */
enum class TabGroupStyle(val displayKey: String) {
  PILL("EditorGroupsSettings.tabGroupStyle.pill"),
  ROUNDED_RECTANGLE("EditorGroupsSettings.tabGroupStyle.roundedRectangle"),
  BORDER("EditorGroupsSettings.tabGroupStyle.border"),
  UNDERLINE("EditorGroupsSettings.tabGroupStyle.underline");

  companion object {
    /** Parses a stored name, defaulting to [PILL]. */
    fun fromName(name: String?): TabGroupStyle = entries.firstOrNull { it.name == name } ?: PILL
  }
}
