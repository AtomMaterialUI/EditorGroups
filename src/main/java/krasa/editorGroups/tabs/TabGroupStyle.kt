package krasa.editorGroups.tabs

import krasa.editorGroups.messages.EditorGroupsBundle.message

/** How a Tab Group is drawn around its tabs. */
enum class TabGroupStyle {
  PILL,
  ROUNDED_RECTANGLE,
  BORDER,
  UNDERLINE;

  /** Localized text, resolved on each access so it follows the current locale. */
  val displayName: String
    get() = when (this) {
      PILL              -> message("EditorGroupsSettings.tabGroupStyle.pill")
      ROUNDED_RECTANGLE -> message("EditorGroupsSettings.tabGroupStyle.roundedRectangle")
      BORDER            -> message("EditorGroupsSettings.tabGroupStyle.border")
      UNDERLINE         -> message("EditorGroupsSettings.tabGroupStyle.underline")
    }

  companion object {
    /** Parses a stored name, defaulting to [PILL]. */
    fun fromName(name: String?): TabGroupStyle = entries.firstOrNull { it.name == name } ?: PILL
  }
}
